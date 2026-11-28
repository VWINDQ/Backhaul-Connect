package com.backhaulconnect;

import com.backhaulconnect.routing.infrastructure.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.springframework.test.context.TestContextManager;
import org.springframework.context.ConfigurableApplicationContext;

/** Explicit opt-in only: one isolated backend journey, eight paced provider requests, no load test. */
public final class LiveBackendFlowSmoke extends PublicMatchingSupport {
    public static void main(String[] args) throws Exception {
        String url = System.getProperty("backhaul.routing.base-url");
        if (url == null) throw new IllegalArgumentException("Explicit provider URL required");
        var manager = new TestContextManager(LiveBackendFlowSmoke.class);
        var test = new LiveBackendFlowSmoke();
        var report = new LinkedHashMap<String,Object>();
        report.put("scope", "One non-commercial public API journey on isolated real MySQL; eight sequential OSRM requests paced >=1.1s; public Berlin coordinates, no truck suitability or benchmark claim");
        report.put("policyReviewed", "https://github.com/Project-OSRM/osrm-backend/wiki/Demo-server and https://routing.openstreetmap.de/about.html");
        try {
            manager.prepareTestInstance(test);
            test.reset();
            test.clock.set(Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS));
            report.put("applicationClockFixedAtInvocation",test.clock.instant().toString());
            var s=test.scenario();
            test.expect(200,test.call("PATCH","/api/v1/trips/"+s.trip(),Map.of("rowVersion","0",
                    "origin",test.location("Public Berlin origin","52.517037","13.388860"),
                    "destination",test.location("Public Berlin destination","52.500310","13.419776")),s.carrier()));
            test.expect(200,test.call("PATCH","/api/v1/requests/"+s.request(),Map.of("rowVersion","0",
                    "pickup",test.location("Public Berlin pickup","52.529407","13.397634"),
                    "dropoff",test.location("Public Berlin dropoff","52.523219","13.428555")),s.shipper()));
            var properties=new RoutingProperties(RoutingProperties.Mode.LIVE,url,"driving",5000,10000,30000,2000000,0,1,1000,1100,"routing/phase5-demo.json");
            try(var adapter=new OsrmRoutingService(properties,test.json,test.clock)) {
                test.routing.delegate=adapter;
                test.publicFlow(s);
            }
            String storedTime=test.jdbc.queryForObject("SELECT DATE_FORMAT(delivered_at,'%Y-%m-%d %H:%i:%s.%f') FROM bookings",String.class);
            org.junit.jupiter.api.Assertions.assertEquals(java.time.LocalDateTime.ofInstant(test.clock.instant(),java.time.ZoneOffset.UTC),
                    test.jdbc.queryForObject("SELECT delivered_at FROM bookings",java.time.LocalDateTime.class));
            report.put("rawIsoUtcDeliveredAt",storedTime);
            report.put("status","PASS");report.put("sourceKind","LIVE");
            var evidence=test.json.readTree(test.jdbc.queryForObject("SELECT accepted_route_metrics_json FROM bookings",String.class));
            var safeEvidence=new LinkedHashMap<String,Object>();
            for(String field:List.of("source","computedAt","originalDistanceKm","newDistanceKm","detourKm","originalDurationSeconds","legDurationsSeconds","etas"))
                safeEvidence.put(field,evidence.get(field));
            report.put("acceptedEvidence",safeEvidence);
        } catch (Throwable failure) {
            report.put("status","FAILED");report.put("failureType",failure.getClass().getSimpleName());
        } finally {
            if(test.context instanceof ConfigurableApplicationContext context)context.close();
            MYSQL.stop();
        }
        var json=new tools.jackson.databind.ObjectMapper();
        Files.writeString(Path.of("target/live-backend-flow-smoke.json"),json.writerWithDefaultPrettyPrinter().writeValueAsString(report));
        System.out.println("LIVE backend flow: "+report.get("status"));
        if(!report.get("status").equals("PASS"))throw new IllegalStateException("LIVE backend flow failed; no fallback");
    }
}
