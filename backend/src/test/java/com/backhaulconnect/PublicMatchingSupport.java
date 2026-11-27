package com.backhaulconnect;

import com.backhaulconnect.routing.infrastructure.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

abstract class PublicMatchingSupport extends BookingHttpSupport {
    String search(Scenario s) { return "/api/v1/requests/"+s.request()+"/matches"; }
    String publicQuote(Scenario s) throws Exception {
        return expect(200,call("GET",search(s)+"/"+s.trip()+"/route",null,s.shipper())).get("quoteToken").asString();
    }
    String publicSubmit(Scenario s,String quote) throws Exception {
        return expect(201,call("POST","/api/v1/bookings",Map.of("requestId",s.request(),"tripId",s.trip(),"quoteToken",quote),s.shipper())).get("id").asString();
    }
    void publicFlow(Scenario s) throws Exception {
        var result=expect(200,call("GET",search(s),null,s.shipper()));assertEquals(1,result.get("eligibleCount").asInt());
        String id=publicSubmit(s,publicQuote(s));
        assertEquals("PENDING",state("bookings",id));assertEquals("600.000",weight(s.trip()));
        var accepted=expect(200,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));
        assertEquals("ACCEPTED",accepted.get("status").asString());assertEquals("300.000",weight(s.trip()));
        for(String command:List.of("pickup","start-delivery","deliver"))expect(200,call("POST","/api/v1/bookings/"+id+"/"+command,Map.of(),s.carrier()));
        assertEquals("DELIVERED",expect(200,call("GET","/api/v1/bookings/"+id,null,s.shipper())).get("status").asString());
        assertEquals("COMPLETED",state("backhaul_trips",s.trip()));assertEquals("COMPLETED",state("shipment_requests",s.request()));
        assertEquals(5,events(id));assertEquals(5,expect(200,call("GET","/api/v1/bookings/"+id+"/history",null,s.shipper())).get("items").size());
    }

}
