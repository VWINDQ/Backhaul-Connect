package com.backhaulconnect;

import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ImpactHttpIT extends PublicMatchingSupport {
    final String range="?from=2026-11-30T00:00:00Z&to=2026-12-11T00:00:00Z";
    String complete(Scenario s) throws Exception {
        String id=publicSubmit(s,publicQuote(s));
        for(String command:List.of("accept","pickup","start-delivery","deliver"))expect(200,call("POST","/api/v1/bookings/"+id+"/"+command,Map.of(),s.carrier()));
        assertEquals("DELIVERED",state("bookings",id));
        assertEquals("2026-12-01 00:00:00.000000",jdbc.queryForObject("SELECT DATE_FORMAT(delivered_at,'%Y-%m-%d %H:%i:%s.%f') FROM bookings WHERE id=?",String.class,id));
        return id;
    }
    void baseline(String id,String cost,String originalFactor,String loadedFactor) {
        var writes=context.getBean(com.backhaulconnect.shared.application.DomainWrites.class);
        writes.execute(()->jdbc.update("""
                INSERT INTO impact_baselines(booking_id,reference_cost_thb,avoided_separate_distance_km,original_factor,separate_factor,
                    loaded_factor,cost_source,emission_source,assumptions,source_kind,created_at)
                VALUES(?,?,10,?,0.1,?,'Synthetic unit cost, not observed','Synthetic unit factors, not observed',
                    'Explicit synthetic correctness fixture only; not a measured benefit','SYNTHETIC',?)
                """,id,cost,originalFactor,loadedFactor,LocalDateTime.ofInstant(clock.instant(),ZoneOffset.UTC)));
    }
    @Test void AC65_67_74_75_snapshotUtilizationCoverageSavingsAndScope() throws Exception {
        var s=scenario();expect(200,call("PATCH","/api/v1/trips/"+s.trip(),Map.of("rowVersion","0","originalLoad",Map.of("weightKg","400")),s.carrier()));
        String id=complete(s);baseline(id,"3500","0.5","1");
        clock.set(Instant.parse("2026-12-11T00:00:00Z"));
        var response=call("GET","/api/v1/impact/me"+range,null,s.shipper());var impact=expect(200,response);
        assertEquals("no-store",response.getResponse().getHeader("Cache-Control"));
        assertEquals(1,impact.get("completedShipments").asInt(),impact.toString());assertEquals(1,impact.get("successfulMatches").asInt());
        assertEquals(1,impact.get("matchingCohortSize").asInt());assertEquals("100.00",impact.get("matchingSuccessRate").asString());
        assertEquals("70.00",impact.get("weightUtilization").asString());assertTrue(impact.get("volumeUtilization").isNull());
        assertEquals("50.00",impact.get("reservedWeightShare").asString());assertEquals("50.00",impact.get("reservedVolumeShare").asString());
        assertEquals("1700.00",impact.get("estimatedCostSavingsThb").asString());assertEquals("-304.000000",impact.get("estimatedCo2AvoidedKg").asString());
        assertEquals(1,impact.at("/metricCoverage/missing/volumeUtilization").asInt());assertEquals("SYNTHETIC",impact.at("/metricCoverage/provenance/0/sourceKind").asString());
        assertEquals(1,impact.get("benefitedShippers").asInt());assertFalse(impact.get("assumptions").isEmpty());
        var carrier=expect(200,call("GET","/api/v1/impact/me"+range,null,s.carrier()));
        assertTrue(carrier.get("matchingSuccessRate").isNull());assertTrue(carrier.get("matchingCohortSize").isNull());
        var other=actor("SHIPPER");var empty=expect(200,call("GET","/api/v1/impact/me"+range,null,other));
        assertEquals(0,empty.get("completedShipments").asInt());assertTrue(empty.get("estimatedCostSavingsThb").isNull());
        assertTrue(empty.get("weightUtilization").isNull());assertTrue(empty.get("matchingSuccessRate").isNull());
        var directory=Path.of("target/api-contract");Files.createDirectories(directory);
        Files.writeString(directory.resolve("impact-examples.json"),json.writerWithDefaultPrettyPrinter().writeValueAsString(List.of(
                Map.of("name","impact-known-and-missing","responseSchema","ImpactView","response",impact),
                Map.of("name","impact-empty","responseSchema","ImpactView","response",empty))));
    }
    @Test void AC67_68_missingBaselinesStayNullAndNegativeEstimatesRemainValid() throws Exception {
        var s=scenario();String id=complete(s);clock.set(Instant.parse("2026-12-11T00:00:00Z"));
        var missing=expect(200,call("GET","/api/v1/impact/me"+range,null,s.shipper()));
        assertTrue(missing.get("estimatedCostSavingsThb").isNull());assertTrue(missing.get("estimatedCo2AvoidedKg").isNull());
        assertEquals(1,missing.at("/metricCoverage/missing/estimatedCo2AvoidedKg").asInt());
        baseline(id,"1700","0.5","1");
        var negative=expect(200,call("GET","/api/v1/impact/me"+range,null,s.shipper()));
        assertEquals("-100.00",negative.get("estimatedCostSavingsThb").asString());assertEquals("-304.000000",negative.get("estimatedCo2AvoidedKg").asString());
    }
    @Test void DD07_acceptedActualShorterRouteAndImmutableMaximumAreUsed() throws Exception {
        var s=scenario();routing.rerouted=new BigDecimal("600");String id=publicSubmit(s,publicQuote(s));
        routing.rerouted=new BigDecimal("599");
        for(String command:List.of("accept","pickup","start-delivery","deliver"))expect(200,call("POST","/api/v1/bookings/"+id+"/"+command,Map.of(),s.carrier()));
        baseline(id,"3500","0.5","1");clock.set(Instant.parse("2026-12-11T00:00:00Z"));
        var impact=expect(200,call("GET","/api/v1/impact/me"+range,null,s.shipper()));
        assertEquals("-298.000000",impact.get("estimatedCo2AvoidedKg").asString());
        assertEquals("600.000",bookings.findById(Long.parseLong(id)).orElseThrow().quote().evidence().metrics().newDistanceKm().toPlainString());
    }
    @Test void snapshotRangeIsHalfOpenCurrentOnlyAndInvalidRangeIs400() throws Exception {
        var s=scenario();complete(s);
        expect(400,call("GET","/api/v1/impact/me"+range,null,s.shipper()));
        expect(400,call("GET","/api/v1/impact/me?from=invalid&to=2026-12-01T00:00:00Z",null,s.shipper()));
        var before=expect(200,call("GET","/api/v1/impact/me?from=2026-11-30T00:00:00Z&to=2026-12-01T00:00:00Z",null,s.shipper()));
        assertEquals(0,before.get("completedShipments").asInt());
        clock.set(Instant.parse("2026-12-01T00:00:00.000001Z"));
        var included=expect(200,call("GET","/api/v1/impact/me?from=2026-12-01T00:00:00Z&to=2026-12-01T00:00:00.000001Z",null,s.shipper()));
        assertEquals(1,included.get("completedShipments").asInt());
    }
    @Test void AC65_currentMySqlSnapshotCountsSixDeliveredOfTenAndExcludesPendingSuccesses() throws Exception {
        var carrier=actor("CARRIER");var shipper=actor("SHIPPER");
        for(int i=0;i<10;i++) {
            String v=vehicle(carrier);String trip=expect(201,call("POST","/api/v1/trips",tripBody(v),carrier)).get("id").asString();
            String request=expect(201,call("POST","/api/v1/requests",requestBody(),shipper)).get("id").asString();
            var s=new Scenario(carrier,shipper,v,trip,request);
            if(i<6)complete(s);else publicSubmit(s,publicQuote(s));
        }
        clock.set(Instant.parse("2026-12-11T00:00:00Z"));
        var impact=expect(200,call("GET","/api/v1/impact/me"+range,null,shipper));
        assertEquals(6,impact.get("completedShipments").asInt());assertEquals(6,impact.get("successfulMatches").asInt());
        assertEquals(10,impact.get("matchingCohortSize").asInt());assertEquals("60.00",impact.get("matchingSuccessRate").asString());
    }
}
