package com.backhaulconnect;

import com.backhaulconnect.routing.infrastructure.OsrmRoutingService;
import com.backhaulconnect.routing.infrastructure.RoutingProperties;
import com.backhaulconnect.shared.domain.Location;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.LinkedHashMap;
import tools.jackson.databind.ObjectMapper;

/** Explicit opt-in CLI smoke, never a default test or public application endpoint. */
public final class LiveRoutingSmoke {
    private static Location point(String latitude, String longitude) {
        return new Location("Public Berlin demo coordinate", new BigDecimal(latitude), new BigDecimal(longitude));
    }

    public static void main(String[] args) throws Exception {
        String url = System.getProperty("backhaul.routing.base-url");
        if (url == null) throw new IllegalArgumentException("Explicit server-configured provider URL required");
        var properties = new RoutingProperties(RoutingProperties.Mode.LIVE,url,"driving",5000,10000,30000,
                2000000,0,1,1000,1100,"routing/phase5-demo.json");
        var json = new ObjectMapper();
        var result = new LinkedHashMap<String,Object>();
        result.put("provider",url);
        result.put("policyReviewed","https://github.com/Project-OSRM/osrm-backend/wiki/Demo-server and https://routing.openstreetmap.de/about.html");
        result.put("scope","One non-commercial comparison, two sequential requests <=1 request/second; public Berlin coordinates; not a performance or truck-suitability test");
        try (var service = new OsrmRoutingService(properties,json,Clock.systemUTC())) {
            var metrics = service.compare(point("52.517037","13.388860"),point("52.529407","13.397634"),
                    point("52.523219","13.428555"),point("52.500310","13.419776"));
            result.put("status","PASS");result.put("sourceKind",metrics.source().kind().name());
            result.put("profile",metrics.source().profile());result.put("datasetVersion",metrics.source().datasetVersion());
            result.put("computedAt",metrics.computedAt().toString());result.put("originalDistanceKm",metrics.originalDistanceKm().toPlainString());
            result.put("newDistanceKm",metrics.newDistanceKm().toPlainString());result.put("detourKm",metrics.detourKm().toPlainString());
            result.put("originalDurationSeconds",metrics.originalDurationSeconds().toPlainString());
            result.put("newLegDurationsSeconds",metrics.legDurationsSeconds().stream().map(BigDecimal::toPlainString).toList());
            result.put("originalGeometryPoints",metrics.originalGeometry()==null?null:metrics.originalGeometry().coordinates().size());
            result.put("newGeometryPoints",metrics.newGeometry()==null?null:metrics.newGeometry().coordinates().size());
        } catch (RuntimeException failure) {
            result.put("status","FAILED");result.put("failureType",failure.getClass().getSimpleName());
            result.put("liveRoutingVerified",false);
        }
        Files.writeString(Path.of("target/live-routing-smoke.json"),json.writerWithDefaultPrettyPrinter().writeValueAsString(result));
        System.out.println(json.writeValueAsString(result));
        if (!result.get("status").equals("PASS")) throw new IllegalStateException("LIVE smoke failed; no fallback was attempted");
    }
}
