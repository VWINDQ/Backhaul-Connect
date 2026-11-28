package com.backhaulconnect;

import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MatchingBoundaryHttpIT extends PublicMatchingSupport {
    @Test void AC24_31_exactWeightVolumeDetourAndBudgetPassAndOneUnitExcessIsExcluded() throws Exception {
        var s=scenario();
        expect(200,call("PATCH","/api/v1/trips/"+s.trip(),Map.of("rowVersion","0","advertisedCapacity",capacity("300","1.2"),"basePriceThb","1500"),s.carrier()));
        routing.rerouted=new BigDecimal("650");
        var exact=expect(200,call("GET",search(s),null,s.shipper()));assertEquals(1,exact.get("eligibleCount").asInt());
        assertEquals("2500.00",exact.at("/items/0/estimatedCostThb").asString());assertEquals("50.000",exact.at("/items/0/detourKm").asString());
        assertEquals("20.00",exact.at("/items/0/score").asString());
        routing.rerouted=new BigDecimal("650.001");assertEquals(0,expect(200,call("GET",search(s),null,s.shipper())).get("eligibleCount").asInt());
        routing.rerouted=new BigDecimal("650");
        expect(200,call("PATCH","/api/v1/requests/"+s.request(),Map.of("rowVersion","0","budgetThb","2499.99"),s.shipper()));
        assertEquals(0,expect(200,call("GET",search(s),null,s.shipper())).get("eligibleCount").asInt());
        expect(409,call("GET",search(s)+"/"+s.trip()+"/route",null,s.shipper()));
        routing.delegate=(a,b,c,d)->{throw new AssertionError("Capacity-incompatible candidate must not route");};
        var cargo=new HashMap<String,Object>((Map<String,Object>)requestBody().get("cargo"));cargo.put("capacity",capacity("300.001","1.2"));
        expect(200,call("PATCH","/api/v1/requests/"+s.request(),Map.of("rowVersion","1","budgetThb","2500","cargo",cargo),s.shipper()));
        assertEquals(0,expect(200,call("GET",search(s),null,s.shipper())).get("eligibleCount").asInt());
        cargo.put("capacity",capacity("300","1.201"));
        expect(200,call("PATCH","/api/v1/requests/"+s.request(),Map.of("rowVersion","2","cargo",cargo),s.shipper()));
        assertEquals(0,expect(200,call("GET",search(s),null,s.shipper())).get("eligibleCount").asInt());
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));assertEquals("300.000",weight(s.trip()));
    }
}
