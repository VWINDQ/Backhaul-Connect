package com.backhaulconnect.routing.infrastructure;

import com.backhaulconnect.booking.domain.validation.Geometry;
import com.backhaulconnect.booking.domain.validation.RouteMetrics;
import com.backhaulconnect.booking.domain.validation.RouteSource;
import com.backhaulconnect.booking.domain.validation.RoutingService;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.domain.DomainFailure;
import com.backhaulconnect.shared.domain.Location;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public final class OsrmRoutingService implements RoutingService, AutoCloseable {
    private record ProviderRoute(BigDecimal meters, BigDecimal seconds, List<BigDecimal> legs,
                                 Geometry geometry, String dataset) {}
    private final RoutingProperties properties;
    private final tools.jackson.databind.ObjectReader numbers;
    private final Clock clock;
    private final HttpClient client;
    private final Semaphore comparisons;
    private long nextRequestNanos;

    public OsrmRoutingService(RoutingProperties properties, ObjectMapper json, Clock clock) {
        if (properties.mode() != RoutingProperties.Mode.LIVE) throw new IllegalArgumentException("LIVE configuration required");
        this.properties = properties;
        this.numbers = json.reader().with(tools.jackson.databind.DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS);
        this.clock = clock;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(properties.connectTimeoutMs()))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        this.comparisons = new Semaphore(properties.concurrency(), true);
    }

    private DomainFailure unavailable() {
        return new DomainFailure("ROUTING_UNAVAILABLE", "Routing provider unavailable or invalid response");
    }

    private synchronized void pace(long deadline) throws InterruptedException {
        long now = System.nanoTime();
        long wait = Math.max(0, nextRequestNanos - now);
        if (wait >= deadline - now) throw unavailable();
        TimeUnit.NANOSECONDS.sleep(wait);
        nextRequestNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(properties.minimumIntervalMs());
    }

    private URI uri(List<Location> locations) {
        String coordinates = String.join(";", locations.stream().map(location ->
                location.longitude().toPlainString() + "," + location.latitude().toPlainString()).toList());
        return URI.create(properties.baseUrl().replaceAll("/+$", "") + "/route/v1/" + properties.profile()
                + "/" + coordinates + "?alternatives=false&steps=false&geometries=geojson&overview=full&generate_hints=false");
    }

    private ProviderRoute fetch(List<Location> locations, long deadline) throws InterruptedException {
        for (int attempt = 0; attempt <= properties.retries(); attempt++) {
            pace(deadline);
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) throw unavailable();
            long timeout = Math.min(remaining, TimeUnit.MILLISECONDS.toNanos(properties.requestTimeoutMs()));
            var request = HttpRequest.newBuilder(uri(locations)).timeout(Duration.ofNanos(timeout))
                    .header("Accept", "application/json")
                    .header("User-Agent", "Backhaul-Connect/0.1 (+https://github.com/VWINDQ/Backhaul-Connect)")
                    .GET().build();
            var response = client.sendAsync(request, info -> new LimitedBodySubscriber(
                    properties.maxResponseBytes(), info.headers().firstValueAsLong("Content-Length").orElse(-1)));
            try {
                HttpResponse<byte[]> received = response.get(timeout, TimeUnit.NANOSECONDS);
                if (received.statusCode() >= 500 && attempt < properties.retries()) continue;
                if (received.statusCode() != 200) throw unavailable();
                String contentType = received.headers().firstValue("Content-Type").orElse("");
                if (!contentType.toLowerCase(java.util.Locale.ROOT).startsWith("application/json")) throw unavailable();
                return parse(received.body(), locations.size());
            } catch (ExecutionException | TimeoutException failure) {
                response.cancel(true);
                if (attempt == properties.retries()) throw unavailable();
            } catch (InterruptedException interrupted) {
                response.cancel(true);
                throw interrupted;
            }
        }
        throw unavailable();
    }

    private BigDecimal number(JsonNode value) {
        if (value == null || !value.isNumber()) throw unavailable();
        BigDecimal result = new BigDecimal(value.asString());
        if (result.signum() < 0 || result.precision() > 30 || result.scale() < -12 || result.scale() > 12)
            throw unavailable();
        return result;
    }

    private Geometry geometry(JsonNode value) {
        if (value == null || value.isNull()) return null;
        if (!value.isObject() || !value.path("type").asString().equals("LineString")
                || !value.path("coordinates").isArray()) throw unavailable();
        var points = new ArrayList<List<BigDecimal>>();
        for (JsonNode point : value.get("coordinates")) {
            if (!point.isArray() || point.size() != 2 || !point.get(0).isNumber() || !point.get(1).isNumber()) throw unavailable();
            points.add(List.of(new BigDecimal(point.get(0).asString()), new BigDecimal(point.get(1).asString())));
        }
        return new Geometry(points);
    }

    private ProviderRoute parse(byte[] bytes, int waypoints) {
        JsonNode body = numbers.readTree(bytes);
        if (!body.path("code").asString().equals("Ok") || !body.path("routes").isArray()
                || body.get("routes").size() != 1 || !body.path("waypoints").isArray()
                || body.get("waypoints").size() != waypoints) throw unavailable();
        for (var waypoint : body.get("waypoints")) {
            var location = waypoint.path("location");
            if (!location.isArray() || location.size() != 2 || !location.get(0).isNumber() || !location.get(1).isNumber()) throw unavailable();
            BigDecimal longitude = new BigDecimal(location.get(0).asString());
            BigDecimal latitude = new BigDecimal(location.get(1).asString());
            if (longitude.abs().compareTo(new BigDecimal("180")) > 0 || latitude.abs().compareTo(new BigDecimal("90")) > 0) throw unavailable();
        }
        var route = body.get("routes").get(0);
        if (!route.path("legs").isArray() || route.get("legs").size() != waypoints - 1) throw unavailable();
        var legs = new ArrayList<BigDecimal>();
        BigDecimal legDistance = BigDecimal.ZERO;
        for (var leg : route.get("legs")) {
            legDistance = legDistance.add(number(leg.get("distance")));
            legs.add(number(leg.get("duration")));
        }
        BigDecimal distance = number(route.get("distance"));
        BigDecimal duration = number(route.get("duration"));
        BigDecimal legDuration = legs.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        // OSRM may round total/leg values separately; this only checks raw provider consistency.
        if (legDistance.subtract(distance).abs().compareTo(new BigDecimal("0.5")) > 0
                || legDuration.subtract(duration).abs().compareTo(new BigDecimal("0.5")) > 0) throw unavailable();
        JsonNode dataset = body.get("data_version");
        if (dataset != null && !dataset.isNull() && (!dataset.isString() || dataset.asString().isBlank() || dataset.asString().length() > 120)) throw unavailable();
        return new ProviderRoute(distance, duration, List.copyOf(legs),
                geometry(route.get("geometry")), dataset == null || dataset.isNull() ? null : dataset.asString());
    }

    @Override public RouteMetrics compare(Location origin, Location pickup, Location dropoff, Location destination) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw new IllegalStateException("Routing cannot run inside a transaction");
        boolean acquired = false;
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(properties.comparisonTimeoutMs());
        try {
            acquired = comparisons.tryAcquire(Math.min(properties.queueTimeoutMs(), properties.comparisonTimeoutMs()), TimeUnit.MILLISECONDS);
            if (!acquired) throw unavailable();
            ProviderRoute original = fetch(List.of(origin, destination), deadline);
            ProviderRoute rerouted = fetch(List.of(origin, pickup, dropoff, destination), deadline);
            if (!Objects.equals(original.dataset(), rerouted.dataset())) throw unavailable();
            var source = new RouteSource(RouteSource.Kind.LIVE, URI.create(properties.baseUrl()).getHost(),
                    properties.profile(), original.dataset(), null);
            return new RouteMetrics(source, Checks.now(clock), original.meters().movePointLeft(3),
                    rerouted.meters().movePointLeft(3), original.seconds(), rerouted.legs(),
                    original.geometry(), rerouted.geometry());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (RuntimeException invalid) {
            throw unavailable();
        } finally {
            if (acquired) comparisons.release();
        }
    }

    @Override public void close() { client.shutdownNow(); }
}
