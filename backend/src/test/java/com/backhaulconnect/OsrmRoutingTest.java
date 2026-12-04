package com.backhaulconnect;

import com.backhaulconnect.booking.domain.validation.RouteSource;
import com.backhaulconnect.routing.infrastructure.*;
import com.backhaulconnect.shared.domain.*;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class OsrmRoutingTest {
    final ObjectMapper json = new ObjectMapper();
    final Clock clock = Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC);
    HttpServer server;
    ExecutorService executor;
    final List<String> paths = new CopyOnWriteArrayList<>();
    final AtomicInteger calls = new AtomicInteger();
    volatile java.util.function.Function<HttpExchange,String> response;
    volatile int status = 200;
    volatile String contentType = "application/json";
    volatile boolean chunked;
    volatile long delay;

    @BeforeEach void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        executor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(executor);
        response = exchange -> valid(exchange, "1000.4", "1000.5", "controlled-v1");
        server.createContext("/route/v1/driving/", exchange -> {
            try {
                calls.incrementAndGet(); paths.add(exchange.getRequestURI().toString());
                if (delay > 0) Thread.sleep(delay);
                byte[] bytes = response.apply(exchange).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.sendResponseHeaders(status, chunked ? 0 : bytes.length);
                exchange.getResponseBody().write(bytes);
            } catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
            finally { exchange.close(); }
        });
        server.start();
    }

    @Test void AC40_original700kmAndNew720kmProduce20kmDetourFromProviderMeters() {
        response = exchange -> valid(exchange, "700000", "720000", "synthetic-AC40-controlled");
        try (var service = new OsrmRoutingService(properties(1000, 2000000, 0, 1), json, clock)) {
            var metrics = compare(service);
            assertEquals(new BigDecimal("700.000"), metrics.originalDistanceKm());
            assertEquals(new BigDecimal("720.000"), metrics.newDistanceKm());
            assertEquals(new BigDecimal("20.000"), metrics.detourKm());
            assertEquals(2, calls.get());
        }
    }

    @AfterEach void stop() {
        server.stop(0);
        executor.shutdownNow();
    }

    RoutingProperties properties(int timeout, int limit, int retries, int concurrency) {
        return new RoutingProperties(RoutingProperties.Mode.LIVE, "http://127.0.0.1:" + server.getAddress().getPort(),
                "driving", 1000, timeout, 5000, limit, retries, concurrency, 100, 0, "routing/phase5-demo.json");
    }
    Location point(String latitude, String longitude) { return new Location("Synthetic point", new BigDecimal(latitude), new BigDecimal(longitude)); }
    List<Location> points() { return List.of(point("52.517037","13.388860"), point("52.529407","13.397634"), point("52.523219","13.428555"), point("52.500310","13.419776")); }
    com.backhaulconnect.booking.domain.validation.RouteMetrics compare(OsrmRoutingService service) {
        var p = points(); return service.compare(p.get(0),p.get(1),p.get(2),p.get(3));
    }
    String valid(HttpExchange exchange, String originalMeters, String newMeters, String dataset) {
        String path = exchange.getRequestURI().getPath();
        String coordinates = path.substring(path.lastIndexOf('/') + 1);
        var waypoints = Arrays.stream(coordinates.split(";")).map(text -> {
            var pair = text.split(","); return Map.of("location", List.of(new BigDecimal(pair[0]), new BigDecimal(pair[1])));
        }).toList();
        BigDecimal distance = new BigDecimal(waypoints.size() == 2 ? originalMeters : newMeters);
        var legs = new ArrayList<Map<String,Object>>();
        for (int i = 0; i < waypoints.size() - 1; i++) legs.add(Map.of("distance", i == 0 ? distance : BigDecimal.ZERO, "duration", new BigDecimal("60")));
        var route = Map.of("distance", distance, "duration", 60 * legs.size(), "legs", legs,
                "geometry", Map.of("type", "LineString", "coordinates", waypoints.stream().map(w -> w.get("location")).toList()));
        var body = new LinkedHashMap<String,Object>();
        body.put("code", "Ok"); body.put("routes", List.of(route)); body.put("waypoints", waypoints);
        if (dataset != null) body.put("data_version", dataset);
        return json.writeValueAsString(body);
    }

    @Test void AC39_43_actualHttpAdapterUsesWaypointOrderCanonicalMetersAndProvenance() {
        try (var service = new OsrmRoutingService(properties(1000, 2000000, 0, 1), json, clock)) {
            var metrics = compare(service);
            assertEquals("1.000", metrics.originalDistanceKm().toPlainString());
            assertEquals("1.001", metrics.newDistanceKm().toPlainString());
            assertEquals("0.001", metrics.detourKm().toPlainString());
            assertEquals(RouteSource.Kind.LIVE, metrics.source().kind());
            assertEquals("controlled-v1", metrics.source().datasetVersion());
            assertEquals(3, metrics.legDurationsSeconds().size());
            assertNotNull(metrics.newGeometry());
            assertEquals(2, calls.get());
            assertTrue(paths.get(0).contains("13.388860,52.517037;13.419776,52.500310"));
            assertTrue(paths.get(1).contains("13.388860,52.517037;13.397634,52.529407;13.428555,52.523219;13.419776,52.500310"));
            assertTrue(paths.get(1).contains("alternatives=false"));
        }
    }

    @Test void TC02_decimalLexemesAreNotConvertedThroughBinaryDoubleAndShorterRoutesRemainActual() {
        response = exchange -> valid(exchange, "1000.4", "1234567890.499999999999", null);
        try (var service = new OsrmRoutingService(properties(1000,2000000,0,1),json,clock)) {
            assertEquals("1234567.890", compare(service).newDistanceKm().toPlainString());
        }
        response = exchange -> valid(exchange, "2000", "1000", null);
        try (var service = new OsrmRoutingService(properties(1000,2000000,0,1),json,clock)) {
            var metrics = compare(service);
            assertEquals("1.000", metrics.newDistanceKm().toPlainString());
            assertEquals("0.000", metrics.detourKm().toPlainString());
            assertNull(metrics.source().datasetVersion());
        }
    }

    @Test void malformedProviderResponsesAndDatasetChangesAreUnavailable() {
        var invalidBodies = List.of("{}", "not-json", "{\"code\":\"NoRoute\"}");
        try (var service = new OsrmRoutingService(properties(1000,2000000,0,1),json,clock)) {
            for (String body : invalidBodies) {
                response = exchange -> body;
                assertEquals("ROUTING_UNAVAILABLE", assertThrows(DomainFailure.class, () -> compare(service)).code());
            }
            response = exchange -> valid(exchange,"1000","1001","controlled-v1").replace("\"type\":\"LineString\"", "\"type\":\"Polygon\"");
            assertThrows(DomainFailure.class, () -> compare(service));
            response = exchange -> valid(exchange,"1000","1001", exchange.getRequestURI().getPath().split(";").length == 2 ? "v1" : "v2");
            assertThrows(DomainFailure.class, () -> compare(service));
        }
    }

    @Test void exactLegCountCoordinateRangesNumericUnitsAndMissingGeometryAreValidated() {
        try (var service = new OsrmRoutingService(properties(1000,2000000,0,1),json,clock)) {
            for (String replacement : List.of("legs", "distance", "duration", "coordinates")) {
                response = exchange -> {
                    String original = valid(exchange,"1000","1001","v1");
                    String invalid = switch (replacement) {
                        case "legs" -> original.replace("\"legs\":[", "\"legs\":[],\"discardedLegs\":[");
                        case "distance" -> original.replace("\"distance\":1000", "\"distance\":\"1000\"");
                        case "duration" -> original.replace("\"duration\":60", "\"duration\":-1");
                        default -> original.replace("13.388860", "181.000000");
                    };
                    assertNotEquals(original,invalid);
                    return invalid;
                };
                assertThrows(DomainFailure.class,() -> compare(service));
            }
            response = exchange -> {
                var body = json.readTree(valid(exchange,"1000","1001","v1"));
                ((tools.jackson.databind.node.ObjectNode)body.get("routes").get(0)).putNull("geometry");
                return json.writeValueAsString(body);
            };
            assertNull(compare(service).newGeometry());
        }
    }

    @Test void timeoutOversizedChunkedBodyWrongContentTypeAndRedirectsAreBounded() {
        try (var service = new OsrmRoutingService(properties(100,1024,0,1),json,clock)) {
            delay = 250;
            assertThrows(DomainFailure.class, () -> compare(service));
            delay = 0; chunked = true; response = exchange -> "x".repeat(5000);
            assertThrows(DomainFailure.class, () -> compare(service));
            chunked = false; contentType = "text/html"; response = exchange -> "<html>not routing</html>";
            assertThrows(DomainFailure.class, () -> compare(service));
            status = 302;
            assertThrows(DomainFailure.class, () -> compare(service));
        }
    }

    @Test void transientServerErrorHasAtMostOneConfiguredRetryAndNoTransactionRouting() {
        var first = new AtomicBoolean(true);
        response = exchange -> {
            if (first.getAndSet(false)) { status = 503; return "{}"; }
            status = 200; return valid(exchange,"1000","1001","v1");
        };
        try (var service = new OsrmRoutingService(properties(1000,2000000,1,1),json,clock)) {
            assertNotNull(compare(service)); assertEquals(3,calls.get());
            TransactionSynchronizationManager.setActualTransactionActive(true);
            try { assertThrows(IllegalStateException.class, () -> compare(service)); }
            finally { TransactionSynchronizationManager.setActualTransactionActive(false); }
            assertEquals(3,calls.get());
        }
    }

    @Test void comparisonConcurrencyAndQueueWaitAreBounded() throws Exception {
        var entered = new CountDownLatch(1); var release = new CountDownLatch(1);
        response = exchange -> {
            entered.countDown();
            try { assertTrue(release.await(3,TimeUnit.SECONDS)); } catch (InterruptedException e) { throw new IllegalStateException(e); }
            return valid(exchange,"1000","1001","v1");
        };
        try (var service = new OsrmRoutingService(properties(1000,2000000,0,1),json,clock);
             var tasks = Executors.newVirtualThreadPerTaskExecutor()) {
            var running = tasks.submit(() -> compare(service));
            try { assertTrue(entered.await(3,TimeUnit.SECONDS)); assertThrows(DomainFailure.class, () -> compare(service)); }
            finally { release.countDown(); }
            assertNotNull(running.get(3,TimeUnit.SECONDS)); assertEquals(2,calls.get());
        }
    }

    @Test void explicitFixtureModeNeverDerivesUnknownRoutesAndPublicDemoPolicyIsEnforced() {
        var fixture = new FixtureRoutingService("routing/phase5-demo.json",json,clock);
        var metrics = fixture.compare(point("18.7","99"),point("18.5","99.1"),point("13.8","100.6"),point("13.7","100.5"));
        assertEquals(RouteSource.Kind.FIXTURE,metrics.source().kind()); assertEquals("synthetic-truck-A",metrics.source().fixtureId()); assertNull(metrics.newGeometry());
        assertThrows(DomainFailure.class,() -> fixture.compare(points().get(0),points().get(1),points().get(2),points().get(3)));
        assertThrows(IllegalStateException.class,() -> new FixtureRoutingService("missing-fixture.json",json,clock));
        assertThrows(IllegalArgumentException.class,() -> new RoutingProperties(RoutingProperties.Mode.LIVE,"https://router.project-osrm.org","driving",1000,1000,5000,2000,0,2,100,0,"x"));
        assertThrows(IllegalArgumentException.class,() -> new RoutingProperties(RoutingProperties.Mode.LIVE,"https://user:password@example.invalid","driving",1000,1000,5000,2000,0,1,100,0,"x"));
    }
}
