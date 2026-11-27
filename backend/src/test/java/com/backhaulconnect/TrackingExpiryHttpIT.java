package com.backhaulconnect;
import com.backhaulconnect.booking.application.ExpiryWorker;
import com.backhaulconnect.booking.infrastructure.ExpiryScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
class TrackingExpiryHttpIT extends BookingHttpSupport {
    @Autowired ExpiryWorker expiry;
    @Test void AC57_58_59_62_63_64_trackingHistoryAndDeliveredPrivacy() throws Exception {
        var s=scenario();routing.withGeometry=true;String id=submit(s);expect(200,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));
        clock.set(Instant.parse("2026-12-10T05:00:00.123456Z"));assertEquals(0,expiry.runBatch());assertEquals("ACCEPTED",state("bookings",id));assertEquals("RESERVED",state("backhaul_trips",s.trip()));assertEquals("BOOKED",state("shipment_requests",s.request()));
        assertEquals("PICKED_UP",expect(200,call("POST","/api/v1/bookings/"+id+"/pickup",Map.of(),s.carrier())).get("status").asString());assertEquals("IN_PROGRESS",state("backhaul_trips",s.trip()));assertEquals("IN_TRANSIT",state("shipment_requests",s.request()));
        assertEquals("2026-12-10 05:00:00.123456",jdbc.queryForObject("SELECT DATE_FORMAT(occurred_at,'%Y-%m-%d %H:%i:%s.%f') FROM booking_status_events WHERE booking_id=? AND next_status='PICKED_UP'",String.class,id));
        clock.set(Instant.parse("2026-12-10T05:01:00Z"));assertEquals("IN_TRANSIT",expect(200,call("POST","/api/v1/bookings/"+id+"/start-delivery",Map.of(),s.carrier())).get("status").asString());
        clock.set(Instant.parse("2026-12-10T05:02:00Z"));var delivered=expect(200,call("POST","/api/v1/bookings/"+id+"/deliver",Map.of(),s.carrier()));assertEquals("DELIVERED",delivered.get("status").asString());assertEquals("COMPLETED",state("backhaul_trips",s.trip()));assertEquals("COMPLETED",state("shipment_requests",s.request()));assertEquals("300.000",weight(s.trip()));assertTrue(delivered.get("contacts").isNull());assertFalse(delivered.at("/estimatedRouteSummary/newGeometry").isNull());assertEquals(0,delivered.get("allowedActions").size());
        var shipper=expect(200,call("GET","/api/v1/bookings/"+id,null,s.shipper()));assertEquals("EXACT",shipper.at("/estimatedRouteSummary/origin/precision").asString());assertTrue(shipper.get("contacts").isNull());assertEquals("2026-12-10T05:02:00.000000Z",shipper.get("deliveredAt").asString());
        var history=expect(200,call("GET","/api/v1/bookings/"+id+"/history",null,s.shipper()));assertEquals(5,history.get("total").asInt());var items=history.get("items");var expected=List.of("PENDING","ACCEPTED","PICKED_UP","IN_TRANSIT","DELIVERED");assertEquals("2026-12-10T05:00:00.123456Z",items.get(2).get("occurredAt").asString());long previous=0;
        for(int i=0;i<items.size();i++){var event=items.get(i);long next=Long.parseLong(event.get("id").asString());assertTrue(next>previous);previous=next;assertEquals(expected.get(i),event.get("nextStatus").asString());assertEquals("USER",event.get("actorKind").asString());assertTrue(event.get("actorUserId").isString());assertTrue(event.get("occurredAt").asString().matches(".*\\.[0-9]{6}Z"));if(i==0)assertTrue(event.get("previousStatus").isNull());else assertEquals(expected.get(i-1),event.get("previousStatus").asString());}
        for(String command:List.of("pickup","start-delivery","deliver","accept","reject","cancel"))expect(409,call("POST","/api/v1/bookings/"+id+"/"+command,Map.of(),s.carrier()));assertEquals(5,events(id));assertEquals("300.000",weight(s.trip()));
        expect(404,call("GET","/api/v1/bookings/"+id+"/history",null,actor("SHIPPER")));var page=expect(200,call("GET","/api/v1/bookings/"+id+"/history?page=1&size=2",null,s.shipper()));assertEquals("PICKED_UP",page.at("/items/0/nextStatus").asString());assertEquals(5,page.get("total").asInt());
    }
    @Test void AC60_61_wrongRoleOwnershipSequenceVersionAndCancellationGuard() throws Exception {
        var s=scenario();var id=submit(s);expect(409,call("POST","/api/v1/bookings/"+id+"/deliver",Map.of(),s.carrier()));expect(403,call("POST","/api/v1/bookings/"+id+"/pickup",Map.of(),s.shipper()));expect(404,call("POST","/api/v1/bookings/"+id+"/pickup",Map.of(),actor("CARRIER")));assertEquals(1,events(id));
        expect(200,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));expect(409,call("POST","/api/v1/bookings/"+id+"/pickup",Map.of("rowVersion","0"),s.carrier()));expect(400,call("POST","/api/v1/bookings/"+id+"/pickup",Map.of("status","DELIVERED"),s.carrier()));assertEquals(2,events(id));
        expect(200,call("POST","/api/v1/bookings/"+id+"/pickup",Map.of("rowVersion","1"),s.carrier()));expect(409,call("POST","/api/v1/bookings/"+id+"/cancel",Map.of(),s.shipper()));expect(409,call("POST","/api/v1/bookings/"+id+"/deliver",Map.of(),s.carrier()));assertEquals("300.000",weight(s.trip()));assertEquals(3,events(id));
    }
    @Test void DT_pickupVersusCancelHasOneAtomicWinner() throws Exception {
        var s=scenario();var id=submit(s);expect(200,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));var carrierToken=csrf(s.carrier());var shipperToken=csrf(s.shipper());var barrier=new CyclicBarrier(2);
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()){
            var pickup=executor.submit(()->{barrier.await();return mvc.perform(post("/api/v1/bookings/"+id+"/pickup").session(s.carrier()).header(carrierToken.header(),carrierToken.token()).contentType("application/json").content("{}")).andReturn().getResponse().getStatus();});
            var cancel=executor.submit(()->{barrier.await();return mvc.perform(post("/api/v1/bookings/"+id+"/cancel").session(s.shipper()).header(shipperToken.header(),shipperToken.token()).contentType("application/json").content("{}")).andReturn().getResponse().getStatus();});assertEquals(List.of(200,409),List.of(pickup.get(30,TimeUnit.SECONDS),cancel.get(30,TimeUnit.SECONDS)).stream().sorted().toList());
        }
        assertEquals(3,events(id));if(state("bookings",id).equals("PICKED_UP")){assertEquals("300.000",weight(s.trip()));assertEquals("IN_PROGRESS",state("backhaul_trips",s.trip()));assertEquals("IN_TRANSIT",state("shipment_requests",s.request()));}else{assertEquals("CANCELLED",state("bookings",id));assertEquals("600.000",weight(s.trip()));assertEquals("OPEN",state("backhaul_trips",s.trip()));assertEquals("OPEN",state("shipment_requests",s.request()));}
    }
    @Test void AC21_tripCommandCommitsExpiryWithoutDependingOnWorkerAndUnauthorizedDoesNot() throws Exception {
        var s=scenario();var id=submit(s);var other=actor("CARRIER");clock.set(Instant.parse("2026-12-10T01:00:00Z"));
        expect(404,call("POST","/api/v1/trips/"+s.trip()+"/cancel",Map.of(),other));assertEquals("OPEN",state("backhaul_trips",s.trip()));assertEquals("PENDING",state("bookings",id));
        expect(409,call("POST","/api/v1/trips/"+s.trip()+"/cancel",Map.of("rowVersion","99"),s.carrier()));assertEquals("OPEN",state("backhaul_trips",s.trip()));
        expect(409,call("POST","/api/v1/trips/"+s.trip()+"/cancel",Map.of(),s.carrier()));assertEquals("EXPIRED",state("backhaul_trips",s.trip()));assertEquals("REJECTED",state("bookings",id));assertEquals("OPEN",state("shipment_requests",s.request()));assertEquals(2,events(id));
        var history=expect(200,call("GET","/api/v1/bookings/"+id+"/history",null,s.shipper()));assertEquals("SYSTEM",history.at("/items/1/actorKind").asString());assertTrue(history.at("/items/1/actorUserId").isNull());assertEquals("EXPIRED",history.at("/items/1/reasonCode").asString());assertEquals(0,expiry.runBatch());
    }
    @Test void DR08_requestWindowEqualityAndPendingExpiryCommitsBeforeConflict() throws Exception {
        var s=scenario();var id=submit(s);clock.set(Instant.parse("2026-12-10T04:00:00Z"));expect(409,call("POST","/api/v1/requests/"+s.request()+"/cancel",Map.of(),s.shipper()));assertEquals("PENDING_BOOKING",state("shipment_requests",s.request()));assertEquals("PENDING",state("bookings",id));
        clock.set(Instant.parse("2026-12-10T04:00:00.000001Z"));expect(409,call("PATCH","/api/v1/requests/"+s.request(),Map.of("rowVersion","1","budgetThb","2700"),s.shipper()));assertEquals("EXPIRED",state("shipment_requests",s.request()));assertEquals("REJECTED",state("bookings",id));assertEquals("OPEN",state("backhaul_trips",s.trip()));assertEquals(2,events(id));assertEquals(1,expiry.runBatch());assertEquals(0,expiry.runBatch());assertEquals(2,events(id));
    }
    @Test void periodicEntryRunsRealMySqlBatchAndVehicleCommandCleanupIsRetriable() throws Exception {
        var s=scenario();String id=submit(s);clock.set(Instant.parse("2026-12-10T01:00:00Z"));
        expect(409,call("POST","/api/v1/vehicles/"+s.vehicle()+"/deactivate",Map.of(),s.carrier()));assertEquals("REJECTED",state("bookings",id));expect(200,call("POST","/api/v1/vehicles/"+s.vehicle()+"/deactivate",Map.of(),s.carrier()));
        clock.set(Instant.parse("2026-12-10T04:00:00.000001Z"));new ExpiryScheduler(expiry).tick();assertEquals("EXPIRED",state("shipment_requests",s.request()));assertEquals(0,expiry.runBatch());assertEquals(2,events(id));
    }
    @Test void DT_expiryDuringRoutingWinsAcceptAndDoesNotDuplicateEvents() throws Exception {
        var s=scenario();var id=submit(s);var routed=new CountDownLatch(1);var release=new CountDownLatch(1);routing.beforeReturn.set(()->{routed.countDown();try{assertTrue(release.await(15,TimeUnit.SECONDS));}catch(InterruptedException e){throw new IllegalStateException(e);}});var token=csrf(s.carrier());
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()){
            var accept=executor.submit(()->mvc.perform(post("/api/v1/bookings/"+id+"/accept").session(s.carrier()).header(token.header(),token.token()).contentType("application/json").content("{}")).andReturn().getResponse().getStatus());
            try{assertTrue(routed.await(15,TimeUnit.SECONDS));clock.set(Instant.parse("2026-12-10T01:00:00Z"));assertEquals(1,expiry.runBatch());}finally{release.countDown();}assertEquals(409,accept.get(30,TimeUnit.SECONDS));
        }
        assertEquals("EXPIRED",state("backhaul_trips",s.trip()));assertEquals("REJECTED",state("bookings",id));assertEquals("OPEN",state("shipment_requests",s.request()));assertEquals("600.000",weight(s.trip()));assertEquals(2,events(id));assertEquals(0,expiry.runBatch());
    }
    @Test void pureValidationFailuresDoNotCommitExpiryAsSideEffect() throws Exception {
        var s=scenario();var id=submit(s);clock.set(Instant.parse("2026-12-10T04:00:00.000001Z"));
        expect(400,call("PATCH","/api/v1/requests/"+s.request(),Map.of("rowVersion","1","pickup",location("Invalid same point","13.8","100.6")),s.shipper()));
        expect(400,call("PATCH","/api/v1/trips/"+s.trip(),Map.of("rowVersion","0","origin",location("Invalid same point","13.7","100.5")),s.carrier()));
        expect(400,call("PATCH","/api/v1/vehicles/"+s.vehicle(),Map.of("rowVersion","0","licensePlate"," "),s.carrier()));
        assertEquals("PENDING",state("bookings",id));assertEquals("OPEN",state("backhaul_trips",s.trip()));assertEquals("PENDING_BOOKING",state("shipment_requests",s.request()));assertEquals(1,events(id));
    }

}
