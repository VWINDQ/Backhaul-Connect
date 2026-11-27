package com.backhaulconnect;
import com.backhaulconnect.shared.application.DomainWrites;
import com.backhaulconnect.shared.domain.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
class BookingHttpIT extends BookingHttpSupport {
    @Autowired DomainWrites writes;
    @Test void AC44_45_53_pendingSnapshotCapacityPrivacyAndOwnerListing() throws Exception {
        var s=scenario();routing.withGeometry=true;var id=submit(s);assertEquals("PENDING",state("bookings",id));assertEquals("PENDING_BOOKING",state("shipment_requests",s.request()));assertEquals("600.000",weight(s.trip()));assertEquals(1,events(id));
        assertEquals("2026-12-01 00:00:00.000000",jdbc.queryForObject("SELECT DATE_FORMAT(occurred_at,'%Y-%m-%d %H:%i:%s.%f') FROM booking_status_events WHERE booking_id=? ORDER BY id LIMIT 1",String.class,id),"Audit DATETIME must store actual UTC, independent of JVM timezone");
        java.nio.file.Files.writeString(java.nio.file.Path.of("target/booking-input-example.json"),jdbc.queryForObject("SELECT CAST(booking_input_snapshot_json AS CHAR) FROM bookings WHERE id=?",String.class,id));
        var carrier=expect(200,call("GET","/api/v1/bookings/"+id,null,s.carrier()));var shipper=expect(200,call("GET","/api/v1/bookings/"+id,null,s.shipper()));
        assertEquals("Synthetic cargo",carrier.at("/cargo/name").asString());assertEquals("GENERAL",carrier.at("/cargo/category").asString());assertEquals("300.000",carrier.at("/cargoCapacity/weightKg").asString());assertEquals("1800.00",carrier.get("quotedAmountThb").asString());assertEquals("1700.00",carrier.at("/priceInformation/basePriceThb").asString());
        assertEquals("APPROXIMATE",carrier.at("/shipment/pickup/precision").asString());assertTrue(carrier.at("/shipment/pickup/latitude").isMissingNode());assertEquals("Approximate area",carrier.at("/shipment/pickup/label").asString());assertEquals("EXACT",carrier.at("/estimatedRouteSummary/origin/precision").asString());assertFalse(carrier.at("/estimatedRouteSummary/originalGeometry").isNull());assertTrue(shipper.at("/estimatedRouteSummary/originalGeometry").isNull());
        assertEquals("EXACT",shipper.at("/shipment/pickup/precision").asString());assertEquals("APPROXIMATE",shipper.at("/estimatedRouteSummary/origin/precision").asString());assertTrue(shipper.at("/estimatedRouteSummary/origin/longitude").isMissingNode());
        for(var view:List.of(carrier,shipper)){assertTrue(view.get("contacts").isNull());assertTrue(view.at("/estimatedRouteSummary/newGeometry").isNull());var serialized=json.writeValueAsString(view);for(String forbidden:List.of("passwordHash","quoteToken","route_metrics_json","booking_input_snapshot_json","fixtureId","email","phone"))assertFalse(serialized.contains(forbidden),forbidden);}
        var unrelated=actor("CARRIER");expect(404,call("GET","/api/v1/bookings/"+id,null,unrelated));expect(403,call("GET","/api/v1/requests/"+s.request(),null,s.carrier()));
        assertEquals(0,expect(200,call("GET","/api/v1/bookings",null,unrelated)).get("total").asInt());assertEquals(1,expect(200,call("GET","/api/v1/bookings?status=PENDING",null,s.carrier())).get("total").asInt());
        expect(409,call("PATCH","/api/v1/trips/"+s.trip(),Map.of("rowVersion","0","basePriceThb","1800"),s.carrier()));expect(409,call("PATCH","/api/v1/requests/"+s.request(),Map.of("rowVersion","1","budgetThb","2700"),s.shipper()));
    }
    @Test void AC46_50_51_acceptThenCancelRestoresExactlyOnceAndHidesContactsAgain() throws Exception {
        var s=scenario();routing.withGeometry=true;var id=submit(s);var accepted=expect(200,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));
        assertEquals("ACCEPTED",accepted.get("status").asString());assertEquals("RESERVED",state("backhaul_trips",s.trip()));assertEquals("BOOKED",state("shipment_requests",s.request()));assertEquals("300.000",weight(s.trip()));
        assertEquals("1.200",jdbc.queryForObject("SELECT remaining_volume_m3 FROM backhaul_trips WHERE id=?",BigDecimal.class,s.trip()).toPlainString());assertEquals("EXACT",accepted.at("/shipment/pickup/precision").asString());assertEquals("+66812345678",accepted.at("/contacts/shipper/phone").asString());assertTrue(accepted.at("/contacts/shipper/email").isMissingNode());
        assertFalse(accepted.at("/estimatedRouteSummary/newGeometry").isNull());
        String submitted=jdbc.queryForObject("SELECT CAST(route_metrics_json AS CHAR) FROM bookings WHERE id=?",String.class,id);assertNotNull(jdbc.queryForObject("SELECT accepted_route_metrics_json FROM bookings WHERE id=?",String.class,id));
        var cancelled=expect(200,call("POST","/api/v1/bookings/"+id+"/cancel",Map.of(),s.shipper()));assertEquals("CANCELLED",cancelled.get("status").asString());assertTrue(cancelled.get("contacts").isNull());assertTrue(cancelled.at("/estimatedRouteSummary/originalGeometry").isNull());assertTrue(cancelled.at("/estimatedRouteSummary/newGeometry").isNull());assertEquals("600.000",weight(s.trip()));assertEquals("OPEN",state("backhaul_trips",s.trip()));assertEquals("OPEN",state("shipment_requests",s.request()));assertEquals(3,events(id));
        expect(409,call("POST","/api/v1/bookings/"+id+"/cancel",Map.of(),s.shipper()));assertEquals("600.000",weight(s.trip()));assertEquals(3,events(id));assertEquals(submitted,jdbc.queryForObject("SELECT CAST(route_metrics_json AS CHAR) FROM bookings WHERE id=?",String.class,id));
    }
    @Test void AC47_rejectReopensRequestAndTerminalHistoryDoesNotFollowLaterEdits() throws Exception {
        var s=scenario();var id=submit(s);expect(404,call("POST","/api/v1/bookings/"+id+"/reject",Map.of(),actor("CARRIER")));expect(403,call("POST","/api/v1/bookings/"+id+"/reject",Map.of(),s.shipper()));
        expect(400,call("POST","/api/v1/bookings/"+id+"/reject",Map.of("reasonCode","STALE_QUOTE"),s.carrier()));expect(200,call("POST","/api/v1/bookings/"+id+"/reject",Map.of(),s.carrier()));assertEquals("OPEN",state("shipment_requests",s.request()));
        expect(200,call("PATCH","/api/v1/requests/"+s.request(),Map.of("rowVersion","2","pickup",location("PRIVATE LATER JOB","19.125","101.255")),s.shipper()));
        expect(200,call("PATCH","/api/v1/trips/"+s.trip(),Map.of("rowVersion","0","origin",location("PRIVATE LATER DEPOT","20.255","102.125"),"basePriceThb","2000"),s.carrier()));
        for(var session:List.of(s.carrier(),s.shipper())){var historical=expect(200,call("GET","/api/v1/bookings/"+id,null,session));String encoded=json.writeValueAsString(historical);assertFalse(encoded.contains("PRIVATE LATER"));assertFalse(encoded.contains("19.125"));assertFalse(encoded.contains("102.125"));assertEquals("1800.00",historical.get("quotedAmountThb").asString());assertTrue(historical.get("contacts").isNull());}
        expect(409,call("POST","/api/v1/bookings/"+id+"/reject",Map.of(),s.carrier()));assertEquals(2,events(id));
    }
    @Test void AC48_56_concurrentAcceptOneWinnerAndCompetingPendingRejectedAtomically() throws Exception {
        var s=scenario();String first=submit(s);var shipper2=actor("SHIPPER");String request2=expect(201,call("POST","/api/v1/requests",requestBody(),shipper2)).get("id").asString();String second=expect(201,call("POST","/api/v1/bookings",Map.of("requestId",request2,"tripId",s.trip(),"quoteToken",quote(request2,s.trip())),shipper2)).get("id").asString();
        var barrier=new CyclicBarrier(2);routing.beforeReturn.set(()->{try{barrier.await(10,TimeUnit.SECONDS);}catch(Exception failure){throw new IllegalStateException(failure);}});var token=csrf(s.carrier());
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()){
            var tasks=List.of(first,second).stream().map(id->executor.submit(()->mvc.perform(post("/api/v1/bookings/"+id+"/accept").session(s.carrier()).header(token.header(),token.token()).contentType("application/json").content("{}")).andReturn().getResponse().getStatus())).toList();
            var statuses=new ArrayList<Integer>();for(var task:tasks)statuses.add(task.get(30,TimeUnit.SECONDS));assertEquals(List.of(200,409),statuses.stream().sorted().toList());
        }
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE status='ACCEPTED'",Integer.class));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE status='REJECTED'",Integer.class));assertEquals("300.000",weight(s.trip()));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM shipment_requests WHERE status='BOOKED'",Integer.class));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM shipment_requests WHERE status='OPEN'",Integer.class));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM booking_status_events WHERE reason_code='TRIP_RESERVED' AND actor_kind='SYSTEM' AND actor_user_id IS NULL",Integer.class));assertEquals(4,events(first)+events(second));
    }
    @Test void AC52_midAcceptFailureRollsBackEveryEntityAndEvent() throws Exception {
        var s=scenario();var id=submit(s);bookingFaults.failAccept.set(true);expect(500,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));
        assertEquals("PENDING",state("bookings",id));assertEquals("OPEN",state("backhaul_trips",s.trip()));assertEquals("PENDING_BOOKING",state("shipment_requests",s.request()));assertEquals("600.000",weight(s.trip()));assertEquals(1,events(id));assertNull(jdbc.queryForObject("SELECT accepted_at FROM bookings WHERE id=?",java.sql.Timestamp.class,id));
        expect(200,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));assertEquals(2,events(id));
    }
    @Test void AC54_changedRouteQuoteRejectsAndCommitsBefore409() throws Exception {
        var s=scenario();var id=submit(s);routing.rerouted=new BigDecimal("606");var failure=expect(409,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));assertEquals("STALE_QUOTE",failure.get("code").asString());
        assertEquals("REJECTED",state("bookings",id));assertEquals("OPEN",state("shipment_requests",s.request()));assertEquals("600.000",weight(s.trip()));assertEquals(2,events(id));assertEquals("STALE_QUOTE",jdbc.queryForObject("SELECT reason_code FROM booking_status_events WHERE booking_id=? ORDER BY id DESC LIMIT 1",String.class,id));
    }
    @Test void AC54_contentChangesWhileRoutingRejectStaleUnderGuard() throws Exception {
        var s=scenario();var id=submit(s);
        routing.beforeReturn.set(()->writes.execute(()->{jdbc.update("UPDATE backhaul_trips SET content_revision=content_revision+1,row_version=row_version+1 WHERE id=?",s.trip());return null;}));
        assertEquals("STALE_QUOTE",expect(409,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier())).get("code").asString());assertEquals("REJECTED",state("bookings",id));assertEquals("OPEN",state("shipment_requests",s.request()));
    }
    @Test void TC05_routingFailureRetriesWhileValidButExpiryCommitsWithConflict() throws Exception {
        var s=scenario();var id=submit(s);routing.unavailable=true;expect(503,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));assertEquals("PENDING",state("bookings",id));assertEquals(1,events(id));
        routing.beforeReturn.set(()->clock.set(Instant.parse("2026-12-10T01:00:00Z")));expect(409,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));assertEquals("REJECTED",state("bookings",id));assertEquals("EXPIRED",state("backhaul_trips",s.trip()));assertEquals("OPEN",state("shipment_requests",s.request()));assertEquals(2,events(id));assertEquals("600.000",weight(s.trip()));
    }
    @Test void AC49_55_quoteReplayAndConcurrentSubmitCannotDuplicateRequest() throws Exception {
        var s=scenario();var quote=quote(s.request(),s.trip());var token=csrf(s.shipper());var body=json.writeValueAsString(Map.of("requestId",s.request(),"tripId",s.trip(),"quoteToken",quote));var barrier=new CyclicBarrier(2);
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()){
            Callable<Integer> attempt=()->{barrier.await();return mvc.perform(post("/api/v1/bookings").session(s.shipper()).header(token.header(),token.token()).contentType("application/json").content(body)).andReturn().getResponse().getStatus();};var a=executor.submit(attempt);var b=executor.submit(attempt);assertEquals(List.of(201,409),List.of(a.get(30,TimeUnit.SECONDS),b.get(30,TimeUnit.SECONDS)).stream().sorted().toList());
        }
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));String id=jdbc.queryForObject("SELECT CAST(id AS CHAR) FROM bookings",String.class);expect(200,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));
        var shipper2=actor("SHIPPER");String request2=expect(201,call("POST","/api/v1/requests",requestBody(),shipper2)).get("id").asString();expect(409,call("POST","/api/v1/bookings",Map.of("requestId",request2,"tripId",s.trip(),"quoteToken",quote(request2,s.trip())),shipper2));
    }
    @Test void invalidSubmitOwnershipTokenPriceAndVersionWriteNothing() throws Exception {
        var s=scenario();var quote=quote(s.request(),s.trip());expect(404,call("POST","/api/v1/bookings",Map.of("requestId",s.request(),"tripId",s.trip(),"quoteToken",quote),actor("SHIPPER")));
        expect(409,call("POST","/api/v1/bookings",Map.of("requestId",s.request(),"tripId",s.trip(),"quoteToken",quote+"x"),s.shipper()));expect(400,call("POST","/api/v1/bookings",Map.of("requestId",s.request(),"tripId",s.trip(),"quoteToken",quote,"quotedAmountThb","1"),s.shipper()));assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));
        String id=submit(s);expect(409,call("POST","/api/v1/bookings/"+id+"/accept",Map.of("rowVersion","99"),s.carrier()));expect(400,call("POST","/api/v1/bookings/"+id+"/cancel",Map.of("reasonCode","CARRIER_CANCELLED"),s.shipper()));assertEquals("PENDING",state("bookings",id));assertEquals(1,events(id));
    }
    @Test void DR10_cancelAcceptedAfterDepartureExpiresButConfirmedNeverAutoExpires() throws Exception {
        var s=scenario();var id=submit(s);expect(200,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));clock.set(Instant.parse("2026-12-10T05:00:00Z"));
        assertEquals("RESERVED",expect(200,call("GET","/api/v1/trips/"+s.trip(),null,s.carrier())).get("status").asString());expect(200,call("POST","/api/v1/bookings/"+id+"/cancel",Map.of(),s.carrier()));assertEquals("EXPIRED",state("backhaul_trips",s.trip()));assertEquals("EXPIRED",state("shipment_requests",s.request()));assertEquals("600.000",weight(s.trip()));
    }
}
