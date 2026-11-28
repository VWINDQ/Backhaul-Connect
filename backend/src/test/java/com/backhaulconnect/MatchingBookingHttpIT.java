package com.backhaulconnect;

import com.backhaulconnect.routing.infrastructure.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MatchingBookingHttpIT extends PublicMatchingSupport {
    @Test void FR18_40_publicQuoteToDeliveryWithExplicitFixtureProvider() throws Exception {
        var s=scenario();routing.delegate=new FixtureRoutingService("routing/phase5-demo.json",json,clock);publicFlow(s);
        assertTrue(jdbc.queryForObject("SELECT accepted_route_metrics_json FROM bookings",String.class).contains("FIXTURE"));
    }

    @Test void FR18_40_publicFlowUsesActualHttpOsrmAdapterOutsideTransactions() throws Exception {
        var controlled=new OsrmRoutingTest();controlled.start();
        controlled.response=e->controlled.valid(e,"600000","605000","controlled-public-flow-v1");
        try(var adapter=new OsrmRoutingService(controlled.properties(1000,2000000,0,1),json,clock)) {
            var s=scenario();routing.delegate=adapter;publicFlow(s);
            assertEquals(8,controlled.calls.get());
            String evidence=jdbc.queryForObject("SELECT accepted_route_metrics_json FROM bookings",String.class);
            assertTrue(evidence.contains("LIVE"));assertTrue(evidence.contains("controlled-public-flow-v1"));
            // LIVE enum identifies the HTTP adapter, not independent external verification.
        } finally {controlled.stop();}
    }

    @Test void AC41_54_publicQuotesStillRejectTamperWrongActorRevisionAndExactExpiry() throws Exception {
        var s=scenario();String token=publicQuote(s);
        var body=new HashMap<String,Object>(Map.of("requestId",s.request(),"tripId",s.trip(),"quoteToken",token+"x"));
        expect(409,call("POST","/api/v1/bookings",body,s.shipper()));
        var other=actor("SHIPPER");body.put("quoteToken",token);expect(404,call("POST","/api/v1/bookings",body,other));
        expect(200,call("PATCH","/api/v1/trips/"+s.trip(),Map.of("rowVersion","0","basePriceThb","1701"),s.carrier()));
        expect(409,call("POST","/api/v1/bookings",body,s.shipper()));
        String refreshed=publicQuote(s);body.put("quoteToken",refreshed);clock.set(clock.instant().plusSeconds(600));
        expect(409,call("POST","/api/v1/bookings",body,s.shipper()));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));assertEquals("600.000",weight(s.trip()));
    }

    @Test void AC45_48_publicQuotesKeepAtomicCompetingPendingRejection() throws Exception {
        var s=scenario();String first=publicSubmit(s,publicQuote(s));
        var shipper=actor("SHIPPER");String request=expect(201,call("POST","/api/v1/requests",requestBody(),shipper)).get("id").asString();
        var competitor=new Scenario(s.carrier(),shipper,s.vehicle(),s.trip(),request);
        String second=publicSubmit(competitor,publicQuote(competitor));
        expect(200,call("POST","/api/v1/bookings/"+first+"/accept",Map.of(),s.carrier()));
        assertEquals("REJECTED",state("bookings",second));assertEquals("OPEN",state("shipment_requests",request));
        assertEquals("300.000",weight(s.trip()));expect(409,call("POST","/api/v1/bookings/"+second+"/accept",Map.of(),s.carrier()));
    }
}
