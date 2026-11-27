package com.backhaulconnect;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

class CoreHttpIT extends CoreHttpSupport {
    @Test void AC07_08_09_vehicleValidationOwnershipVersionAndNoMassAssignment() throws Exception {
        var carrier=actor("CARRIER");var other=actor("CARRIER");var shipper=actor("SHIPPER");var body=vehicleBody();
        var created=expect(201,call("POST","/api/v1/vehicles",body,carrier));var id=created.get("id").asString();assertEquals("1000.000",created.at("/maximumCapacity/weightKg").asString());
        expect(404,call("GET","/api/v1/vehicles/"+id,null,other));expect(404,call("PATCH","/api/v1/vehicles/"+id,Map.of("rowVersion","0","licensePlate","OTHER"),other));
        expect(403,call("POST","/api/v1/vehicles",vehicleBody(),shipper));
        expect(409,call("POST","/api/v1/vehicles",body,carrier));
        body.put("maximumCapacity",capacity("-500","5"));expect(400,call("POST","/api/v1/vehicles",body,carrier));
        body=vehicleBody();body.put("supportedCargo",List.of("GENERAL","GENERAL"));expect(400,call("POST","/api/v1/vehicles",body,carrier));
        var updated=expect(200,call("PATCH","/api/v1/vehicles/"+id,Map.of("rowVersion","0","licensePlate","EDITED"),carrier));assertEquals("1",updated.get("rowVersion").asString());
        expect(409,call("PATCH","/api/v1/vehicles/"+id,Map.of("rowVersion","0","licensePlate","STALE"),carrier));
        expect(400,call("PATCH","/api/v1/vehicles/"+id,Map.of("rowVersion",1,"licensePlate","BAD"),carrier));
        expect(400,call("PATCH","/api/v1/vehicles/"+id,Map.of("rowVersion","1","ownerId","2"),carrier));
        expect(200,call("POST","/api/v1/vehicles/"+id+"/deactivate",Map.of(),carrier));
        expect(409,call("POST","/api/v1/trips",tripBody(id),carrier));
    }
    @Test void AC10_12_13_14_15_20_tripConstraintsOwnerEditsAndCancellation() throws Exception {
        var carrier=actor("CARRIER");var v=vehicle(carrier);var body=tripBody(v);
        body.put("advertisedCapacity",capacity("1200","2"));expect(400,call("POST","/api/v1/trips",body,carrier));
        body=tripBody(v);body.put("departureAt","2026-11-30T00:00:00Z");expect(400,call("POST","/api/v1/trips",body,carrier));
        body=tripBody(v);body.put("originalLoad",Map.of("weightKg","500"));expect(400,call("POST","/api/v1/trips",body,carrier));
        var created=expect(201,call("POST","/api/v1/trips",tripBody(v),carrier));var id=created.get("id").asString();assertEquals("OPEN",created.get("status").asString());
        assertEquals("2026-12-10T01:00:00.000000Z",created.get("departureAt").asString());assertEquals(created.get("advertisedCapacity"),created.get("remainingCapacity"));
        expect(409,call("POST","/api/v1/trips",tripBody(v),carrier));
        expect(409,call("POST","/api/v1/vehicles/"+v+"/deactivate",Map.of(),carrier));
        expect(409,call("PATCH","/api/v1/vehicles/"+v,Map.of("rowVersion","0","maximumCapacity",capacity("2000","10")),carrier));
        expect(404,call("GET","/api/v1/trips/"+id,null,actor("CARRIER")));
        expect(400,call("PATCH","/api/v1/trips/"+id,Map.of("rowVersion","0","vehicleId",v),carrier));
        var edited=expect(200,call("PATCH","/api/v1/trips/"+id,Map.of("rowVersion","0","basePriceThb","1800"),carrier));assertEquals("1800.00",edited.get("basePriceThb").asString());
        expect(409,call("PATCH","/api/v1/trips/"+id,Map.of("rowVersion","0","maxDetourKm","60"),carrier));
        expect(400,call("POST","/api/v1/trips/"+id+"/cancel",Map.of("reasonCode","EXPIRED"),carrier));
        assertEquals("CANCELLED",expect(200,call("POST","/api/v1/trips/"+id+"/cancel",Map.of("rowVersion","1","reasonCode","PLAN_CHANGED"),carrier)).get("status").asString());
        expect(409,call("POST","/api/v1/trips/"+id+"/cancel",Map.of(),carrier));
        expect(200,call("POST","/api/v1/vehicles/"+v+"/deactivate",Map.of(),carrier));
    }
    @Test void AC16_17_18_19_23_requestValidationOwnershipEditsAndCancellation() throws Exception {
        var shipper=actor("SHIPPER");var body=requestBody();var created=expect(201,call("POST","/api/v1/requests",body,shipper));var id=created.get("id").asString();assertEquals("OPEN",created.get("status").asString());
        expect(404,call("GET","/api/v1/requests/"+id,null,actor("SHIPPER")));expect(403,call("POST","/api/v1/requests",body,actor("CARRIER")));
        for(var quantity:List.of(capacity("0","1"),capacity("1","0"))){body=requestBody();body.put("cargo",Map.of("name","X","category","GENERAL","capacity",quantity,"requiresTemperatureControl",false,"isHazardous",false));expect(400,call("POST","/api/v1/requests",body,shipper));}
        for(String flag:List.of("requiresTemperatureControl","isHazardous")){body=requestBody();var cargo=new HashMap<>((Map<String,Object>)body.get("cargo"));cargo.put(flag,true);body.put("cargo",cargo);expect(400,call("POST","/api/v1/requests",body,shipper));}
        body=requestBody();body.put("dropoff",body.get("pickup"));expect(400,call("POST","/api/v1/requests",body,shipper));
        body=requestBody();body.put("latestPickupAt","2026-12-10T14:00:00Z");expect(400,call("POST","/api/v1/requests",body,shipper));
        var edited=expect(200,call("PATCH","/api/v1/requests/"+id,Map.of("rowVersion","0","budgetThb","2600"),shipper));assertEquals("2600.00",edited.get("budgetThb").asString());
        // Explicit persisted-state fixture; end-to-end booking guards are verified in 4.6.
        jdbc.update("UPDATE shipment_requests SET status='BOOKED' WHERE id=?",id);
        expect(409,call("PATCH","/api/v1/requests/"+id,Map.of("rowVersion","1","budgetThb","2700"),shipper));
        jdbc.update("UPDATE shipment_requests SET status='OPEN' WHERE id=?",id);
        assertEquals("CANCELLED",expect(200,call("POST","/api/v1/requests/"+id+"/cancel",Map.of("rowVersion","1"),shipper)).get("status").asString());
        expect(409,call("POST","/api/v1/requests/"+id+"/cancel",Map.of(),shipper));
    }
    @Test void AC21_22_effectiveExpiryReadsDoNotWriteAndPaginationIsOwned() throws Exception {
        var carrier=actor("CARRIER");var shipper=actor("SHIPPER");var v=vehicle(carrier);
        var t=expect(201,call("POST","/api/v1/trips",tripBody(v),carrier)).get("id").asString();
        var r=expect(201,call("POST","/api/v1/requests",requestBody(),shipper)).get("id").asString();
        clock.set(Instant.parse("2026-12-10T01:00:00Z"));assertEquals("EXPIRED",expect(200,call("GET","/api/v1/trips/"+t,null,carrier)).get("status").asString());
        assertEquals("OPEN",jdbc.queryForObject("SELECT status FROM backhaul_trips WHERE id=?",String.class,t));
        clock.set(Instant.parse("2026-12-10T04:00:00Z"));assertEquals("OPEN",expect(200,call("GET","/api/v1/requests/"+r,null,shipper)).get("status").asString());
        clock.set(Instant.parse("2026-12-10T04:00:00.000001Z"));assertEquals("EXPIRED",expect(200,call("GET","/api/v1/requests/"+r,null,shipper)).get("status").asString());
        assertEquals("OPEN",jdbc.queryForObject("SELECT status FROM shipment_requests WHERE id=?",String.class,r));
        assertEquals(1,expect(200,call("GET","/api/v1/requests?status=EXPIRED",null,shipper)).get("total").asInt());
        assertEquals(0,expect(200,call("GET","/api/v1/trips?status=OPEN",null,carrier)).get("total").asInt());
        assertEquals(0,expect(200,call("GET","/api/v1/vehicles",null,actor("CARRIER"))).get("total").asInt());
        vehicle(carrier);var first=expect(200,call("GET","/api/v1/vehicles?page=0&size=1",null,carrier));var second=expect(200,call("GET","/api/v1/vehicles?page=1&size=1",null,carrier));assertEquals(2,first.get("total").asInt());assertNotEquals(first.at("/items/0/id"),second.at("/items/0/id"));
        expect(400,call("GET","/api/v1/trips?size=101",null,carrier));expect(400,call("GET","/api/v1/requests?status=MATCHED",null,shipper));
    }
    @Test void DD08_completedPlannedIntervalsStillBlockButAdjacentIsPermitted() throws Exception {
        var carrier=actor("CARRIER");var v=vehicle(carrier);var id=expect(201,call("POST","/api/v1/trips",tripBody(v),carrier)).get("id").asString();
        // Explicit completed-state fixture, not a claim about the delivery endpoint.
        jdbc.update("UPDATE backhaul_trips SET status='COMPLETED' WHERE id=?",id);clock.set(Instant.parse("2026-12-10T10:00:00Z"));
        var body=tripBody(v);body.put("departureAt","2026-12-10T12:00:00Z");body.put("latestArrivalAt","2026-12-10T16:00:00Z");expect(409,call("POST","/api/v1/trips",body,carrier));
        body.put("departureAt","2026-12-10T15:00:00Z");expect(201,call("POST","/api/v1/trips",body,carrier));
        jdbc.update("UPDATE backhaul_trips SET status='RESERVED' WHERE id=?",id);clock.set(Instant.parse("2026-12-10T16:00:00Z"));body.put("departureAt","2026-12-11T01:00:00Z");body.put("latestArrivalAt","2026-12-11T15:00:00Z");expect(409,call("POST","/api/v1/trips",body,carrier));
        assertEquals("TRIP_OVERLAP",expect(409,call("POST","/api/v1/trips",body,carrier)).get("code").asString());
    }
    @Test void DT_concurrentOverlappingTripCreationHasExactlyOneWinner() throws Exception {
        var carrier=actor("CARRIER");var v=vehicle(carrier);var token=csrf(carrier);var payload=json.writeValueAsString(tripBody(v));var barrier=new CyclicBarrier(2);
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()) {
            Callable<Integer> attempt=()->{barrier.await(10,TimeUnit.SECONDS);return mvc.perform(post("/api/v1/trips").session(carrier).header(token.header(),token.token()).contentType("application/json").content(payload)).andReturn().getResponse().getStatus();};
            var a=executor.submit(attempt);var b=executor.submit(attempt);assertEquals(List.of(201,409),new java.util.ArrayList<>(List.of(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS))).stream().sorted().toList());
        }
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM backhaul_trips",Integer.class));
    }
}
