package com.backhaulconnect.routing.infrastructure;

import com.backhaulconnect.booking.domain.validation.RouteMetrics;
import com.backhaulconnect.booking.domain.validation.RouteSource;
import com.backhaulconnect.booking.domain.validation.RoutingService;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.domain.DomainFailure;
import com.backhaulconnect.shared.domain.Location;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Explicit finite synthetic dataset, never a coordinate-distance algorithm or LIVE fallback. */
public final class FixtureRoutingService implements RoutingService {
    private record Fixture(String id, BigDecimal originalKm, BigDecimal newKm,
                           BigDecimal originalSeconds, List<BigDecimal> legs) {}
    private final Map<String, Fixture> fixtures;
    private final Clock clock;
    private final String dataset;

    public FixtureRoutingService(String resource, ObjectMapper json, Clock clock) {
        this.clock = clock;
        try (var input = new ClassPathResource(resource).getInputStream()) {
            JsonNode data = json.readTree(input);
            if (!data.path("schemaVersion").asString().equals("1.0.0") || !data.path("fixtures").isArray())
                throw new IllegalArgumentException("Invalid fixture dataset");
            dataset = Checks.text(data.path("datasetVersion").asString(), "datasetVersion", 120);
            var entries = new HashMap<String, Fixture>();
            for (var entry : data.get("fixtures")) {
                if (entry.path("waypoints").size() != 4 || !entry.path("legDurationsSeconds").isArray())
                    throw new IllegalArgumentException("Invalid fixture waypoints/legs");
                var points = new java.util.ArrayList<Location>();
                for (var point : entry.get("waypoints")) points.add(new Location("Synthetic fixture point",
                        new BigDecimal(point.get("latitude").asString()), new BigDecimal(point.get("longitude").asString())));
                var legs = new java.util.ArrayList<BigDecimal>();
                for (var value : entry.get("legDurationsSeconds")) legs.add(new BigDecimal(value.asString()));
                var fixture = new Fixture(Checks.text(entry.get("id").asString(), "fixtureId", 120),
                        new BigDecimal(entry.get("originalDistanceKm").asString()), new BigDecimal(entry.get("newDistanceKm").asString()),
                        new BigDecimal(entry.get("originalDurationSeconds").asString()), List.copyOf(legs));
                if (entries.put(key(points), fixture) != null) throw new IllegalArgumentException("Duplicate fixture waypoints");
                metrics(fixture); // Validate canonical metric bounds during startup.
            }
            fixtures = Map.copyOf(entries);
        } catch (java.io.IOException | RuntimeException invalid) {
            throw new IllegalStateException("Invalid routing fixture configuration", invalid);
        }
    }

    private String key(List<Location> locations) {
        return String.join(";", locations.stream().map(point -> point.longitude().toPlainString() + "," + point.latitude().toPlainString()).toList());
    }

    private RouteMetrics metrics(Fixture fixture) {
        return new RouteMetrics(new RouteSource(RouteSource.Kind.FIXTURE, "backhaul-demo", "synthetic", dataset, fixture.id()),
                Checks.now(clock), fixture.originalKm(), fixture.newKm(), fixture.originalSeconds(), fixture.legs(), null, null);
    }

    @Override public RouteMetrics compare(Location origin, Location pickup, Location dropoff, Location destination) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) throw new IllegalStateException("Routing cannot run inside a transaction");
        var fixture = fixtures.get(key(List.of(origin, pickup, dropoff, destination)));
        if (fixture == null) throw new DomainFailure("ROUTING_UNAVAILABLE", "No explicitly configured fixture for these waypoints");
        return metrics(fixture);
    }
}
