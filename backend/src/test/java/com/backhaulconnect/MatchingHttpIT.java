package com.backhaulconnect;

import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.routing.infrastructure.FixtureRoutingService;
import com.backhaulconnect.shared.domain.DomainFailure;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

class MatchingHttpIT extends BookingHttpSupport {
    private String matches(Scenario s) { return "/api/v1/requests/" + s.request() + "/matches"; }
    private String route(Scenario s) { return matches(s) + "/" + s.trip() + "/route"; }
    private void privateSafe(tools.jackson.databind.JsonNode value) {
        String raw = value.toString();
        for (String key : List.of("licensePlate", "phone", "passwordHash", "latitude", "longitude", "booking_input_snapshot_json", "route_metrics_json"))
            assertFalse(raw.contains("\"" + key + "\""), key);
        assertFalse(raw.contains("Synthetic origin"));assertFalse(raw.contains("Synthetic destination"));
    }
    @Test void AC24_43_publicResultsAndRouteFollowApprovedFieldsQuotesAndPrivacy() throws Exception {
        var s = scenario();
        routing.delegate = new FixtureRoutingService("routing/phase5-demo.json", json, clock);
        var response = call("GET", matches(s), null, s.shipper());
        var result = expect(200, response);
        assertEquals("no-store", response.getResponse().getHeader("Cache-Control"));
        assertEquals("BALANCED", result.get("strategy").asString());
        assertEquals(1, result.get("evaluatedCount").asInt());assertEquals(1, result.get("eligibleCount").asInt());
        var match = result.get("items").get(0);
        assertEquals("60.30", match.get("score").asString());assertEquals("1800.00", match.get("estimatedCostThb").asString());
        assertEquals("APPROXIMATE", match.at("/routeSummary/origin/precision").asString());
        privateSafe(result);
        var request = requests.findById(Long.parseLong(s.request())).orElseThrow();
        var claims = validation.verify(match.get("quoteToken").asString(), request.shipperId(), request.id(), Long.parseLong(s.trip()));
        assertEquals(600, java.time.Duration.between(claims.issuedAt(), claims.expiresAt()).toSeconds());
        assertEquals("2026-12-01T00:10:00.000000Z", match.get("quoteExpiresAt").asString());
        routing.withGeometry = true; // Even real internal geometry is redacted in public comparison.
        routing.delegate = null;
        var comparison = expect(200, call("GET", route(s) + "?strategy=DISTANCE", null, s.shipper()));
        assertEquals("600.000", comparison.get("originalDistanceKm").asString());
        assertEquals("605.000", comparison.get("newDistanceKm").asString());
        assertEquals(3, comparison.get("legDurationsSeconds").size());
        assertTrue(comparison.get("originalGeometry").isNull());assertTrue(comparison.get("newGeometry").isNull());
        assertEquals("FIXTURE", comparison.at("/source/kind").asString());privateSafe(comparison);
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));
        var directory = Path.of("target/api-contract");Files.createDirectories(directory);
        // Export actual synthetic responses with live signed tokens redacted.
        var savedResult = json.readTree(json.writeValueAsString(result));
        for (var item : savedResult.get("items")) ((tools.jackson.databind.node.ObjectNode)item).put("quoteToken", "<redacted-signed-fixture-token>");
        ((tools.jackson.databind.node.ObjectNode)comparison).put("quoteToken", "<redacted-signed-fixture-token>");
        Files.writeString(directory.resolve("matching-examples.json"), json.writerWithDefaultPrettyPrinter().writeValueAsString(List.of(
                Map.of("name","matching-search","responseSchema","MatchingSearch","response",savedResult),
                Map.of("name","compare-route","responseSchema","RouteView","response",comparison))));
    }

    @Test void AC36_42_emptyPartialAndAllUnavailableHaveDistinctHttpResponses() throws Exception {
        var s = scenario();routing.unavailable = true;
        assertEquals("ROUTING_UNAVAILABLE", expect(503,call("GET",matches(s),null,s.shipper())).get("code").asString());
        var carrier = s.carrier();String v = vehicle(carrier);var body = tripBody(v);body.put("origin",location("Other private origin","18.8","99"));
        expect(201,call("POST","/api/v1/trips",body,carrier));
        var delegate = new FixtureRoutingService("routing/phase5-demo.json",json,clock);
        routing.delegate = (a,b,c,d) -> { if(a.latitude().compareTo(new BigDecimal("18.7"))==0)throw new DomainFailure("ROUTING_UNAVAILABLE","Controlled failure");return delegate.compare(a,b,c,d); };
        routing.unavailable = false;
        var partial = expect(200,call("GET",matches(s),null,s.shipper()));
        assertTrue(partial.get("partial").asBoolean());assertEquals(1,partial.get("routingUnavailableCount").asInt());assertEquals(1,partial.get("eligibleCount").asInt());
        assertEquals("ROUTING_UNAVAILABLE_FOR_SOME_CANDIDATES",partial.get("warnings").get(0).asString());
        routing.delegate = null;routing.rerouted = new BigDecimal("700");
        var empty = expect(200,call("GET",matches(s),null,s.shipper()));assertEquals(0,empty.get("items").size());assertFalse(empty.get("partial").asBoolean());
        expect(409,call("GET",route(s),null,s.shipper()));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));
    }

    @Test void ownershipRolesMalformedInputAndInactiveStateAreCheckedBeforeRouting() throws Exception {
        var s=scenario();var unrelated=actor("SHIPPER");
        routing.delegate=(a,b,c,d)->{throw new AssertionError("Unauthorized routing");};
        for(String path:List.of(matches(s),route(s))) {
            expect(404,call("GET",path,null,unrelated));expect(403,call("GET",path,null,s.carrier()));
            assertEquals(401,mvc.perform(get(path)).andReturn().getResponse().getStatus());
        }
        expect(400,call("GET",matches(s)+"?strategy=NEURAL",null,s.shipper()));
        expect(400,call("GET","/api/v1/requests/invalid/matches",null,s.shipper()));
        expect(409,call("GET",matches(s)+"/9223372036854775807/route",null,s.shipper()));
        clock.set(java.time.Instant.parse("2026-12-10T04:00:00.000001Z"));expect(409,call("GET",matches(s),null,s.shipper()));
    }

    @Test void expensiveEndpointsShareBoundedActorRateLimitWithSafe429() throws Exception {
        var shipper=actor("SHIPPER");String id=expect(201,call("POST","/api/v1/requests",requestBody(),shipper)).get("id").asString();
        String path="/api/v1/requests/"+id+"/matches";
        for(int i=0;i<12;i++) if(i%2==0)expect(200,call("GET",path,null,shipper));else expect(409,call("GET",path+"/1/route",null,shipper));
        var limited=call("GET",path,null,shipper);assertEquals("RATE_LIMITED",expect(429,limited).get("code").asString());
        assertEquals("no-store",limited.getResponse().getHeader("Cache-Control"));
        assertNotNull(limited.getResponse().getHeader("X-Trace-Id"));
        clock.set(clock.instant().plusSeconds(60));expect(200,call("GET",path,null,shipper));
    }
}
