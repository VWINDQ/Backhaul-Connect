package com.backhaulconnect;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.shared.application.DomainWrites;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import static org.junit.jupiter.api.Assertions.*;

class AdminHttpIT extends PublicMatchingSupport {
    record Admin(MockHttpSession session,String id) {}
    Admin admin() throws Exception {
        String email=UUID.randomUUID()+"@example.invalid";String hash=passwords.hash(password);
        var accounts=context.getBean(AccountRepository.class);
        var user=context.getBean(DomainWrites.class).execute(()->accounts.save(User.restore(null,"Synthetic administrator",email,"+66812345678",hash,AccountStatus.ACTIVE,0,Role.ADMINISTRATOR)));
        var session=new MockHttpSession();expect(200,login(session,email,password));return new Admin(session,user.id().toString());
    }
    String userId(MockHttpSession session) throws Exception {return expect(200,call("GET","/api/v1/me",null,session)).get("id").asString();}
    String command(String id,String action) {return "/api/v1/admin/users/"+id+"/"+action;}
    void operationalPrivacy(tools.jackson.databind.JsonNode node) {
        String raw=node.toString();
        for(String key:List.of("passwordHash","email","phone","licensePlate","latitude","longitude","quoteToken","booking_input_snapshot_json","route_metrics_json"))
            assertFalse(raw.contains("\""+key+"\""),key);
        for(String label:List.of("Synthetic origin","Synthetic destination","Synthetic pickup","Synthetic dropoff"))assertFalse(raw.contains(label),label);
    }
    @Test void AC69_72_adminDedicatedListsPrivacyAndNoPartyCommandBypass() throws Exception {
        var s=scenario();String id=publicSubmit(s,publicQuote(s));var admin=admin();
        var examples=new ArrayList<Map<String,Object>>();
        for(String path:List.of("users","trips","requests","bookings")) {
            var response=call("GET","/api/v1/admin/"+path,null,admin.session());var page=expect(200,response);
            assertEquals("no-store",response.getResponse().getHeader("Cache-Control"));assertTrue(page.get("items").size()>0);
            assertEquals(0,page.get("page").asInt());assertEquals(20,page.get("size").asInt());
            if(!path.equals("users"))operationalPrivacy(page);
            else {assertFalse(page.toString().contains("passwordHash"));assertTrue(page.get("items").get(0).has("email"));}
            String schema=switch(path){case "users"->"AdminUserPage";case "trips"->"AdminTripPage";case "requests"->"AdminRequestPage";default->"AdminBookingPage";};
            examples.add(Map.of("name","admin-"+path,"responseSchema",schema,"response",page));
            expect(403,call("GET","/api/v1/admin/"+path,null,s.carrier()));expect(403,call("GET","/api/v1/admin/"+path,null,s.shipper()));
        }
        var book=expect(200,call("GET","/api/v1/admin/bookings",null,admin.session())).get("items").get(0);
        assertTrue(book.get("contacts").isNull());assertTrue(book.get("allowedActions").isEmpty());assertTrue(book.at("/estimatedRouteSummary/newGeometry").isNull());
        assertEquals("APPROXIMATE",book.at("/shipment/pickup/precision").asString());
        for(String action:List.of("accept","reject","cancel","pickup","start-delivery","deliver"))expect(403,call("POST","/api/v1/bookings/"+id+"/"+action,Map.of(),admin.session()));
        String range="?from=2026-11-30T00:00:00Z&to=2026-12-01T00:00:00Z";
        var system=expect(200,call("GET","/api/v1/admin/impact"+range,null,admin.session()));assertEquals("SYSTEM",system.at("/metricCoverage/scope").asString());
        examples.add(Map.of("name","admin-impact","responseSchema","ImpactView","response",system));
        expect(403,call("GET","/api/v1/admin/impact"+range,null,s.shipper()));
        expect(403,call("POST",command(userId(s.shipper()),"suspend"),Map.of(),s.carrier()));
        expect(400,call("GET","/api/v1/admin/users?size=101",null,admin.session()));
        expect(400,call("GET","/api/v1/admin/bookings?status=UNKNOWN",null,admin.session()));
        var directory=Path.of("target/api-contract");Files.createDirectories(directory);
        Files.writeString(directory.resolve("admin-examples.json"),json.writerWithDefaultPrettyPrinter().writeValueAsString(examples));
        assertEquals("PENDING",state("bookings",id));assertEquals(1,events(id));
    }
    @Test void AC70_71_76_openTripAndPendingOrActiveBookingsIndependentlyBlockSuspension() throws Exception {
        var s=scenario();var admin=admin();String carrier=userId(s.carrier());String shipper=userId(s.shipper());
        var errors = new ArrayList<Map<String,Object>>();
        assertOpenWorkDenied("open-trip", carrier, admin, errors);
        String id=publicSubmit(s,publicQuote(s));
        var before=jdbc.queryForMap("SELECT status,row_version,updated_at FROM users WHERE id=?",shipper);
        assertOpenWorkDenied("pending-booking", shipper, admin, errors);
        assertEquals(before,jdbc.queryForMap("SELECT status,row_version,updated_at FROM users WHERE id=?",shipper));assertEquals(1,events(id));
        expect(200,call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));
        assertOpenWorkDenied("active-booking-carrier", carrier, admin, errors);
        assertOpenWorkDenied("active-booking-shipper", shipper, admin, errors);
        Files.writeString(Path.of("target/admin-open-work-errors.json"),json.writerWithDefaultPrettyPrinter().writeValueAsString(errors));
        for(String action:List.of("pickup","start-delivery","deliver"))expect(200,call("POST","/api/v1/bookings/"+id+"/"+action,Map.of(),s.carrier()));
        expect(200,call("POST",command(carrier,"suspend"),Map.of(),admin.session()));
        assertEquals("SUSPENDED",state("users",carrier));assertEquals(5,events(id));assertEquals("300.000",weight(s.trip()));
    }
    private void assertOpenWorkDenied(String name, String target, Admin admin, List<Map<String,Object>> errors) throws Exception {
        var before = jdbc.queryForMap("SELECT status,row_version,updated_at FROM users WHERE id=?",target);
        var eventCount = jdbc.queryForObject("SELECT COUNT(*) FROM booking_status_events",Long.class);
        var response = call("POST",command(target,"suspend"),Map.of(),admin.session());
        var body = expect(409,response);
        assertEquals("ACCOUNT_HAS_OPEN_WORK",body.get("code").asString());
        assertEquals(0,body.get("fieldErrors").size());
        assertEquals(body.get("traceId").asString(),response.getResponse().getHeader("X-Trace-Id"));
        assertEquals("no-store",response.getResponse().getHeader("Cache-Control"));
        assertEquals(before,jdbc.queryForMap("SELECT status,row_version,updated_at FROM users WHERE id=?",target));
        assertEquals(eventCount,jdbc.queryForObject("SELECT COUNT(*) FROM booking_status_events",Long.class));
        errors.add(Map.of("name",name,"httpStatus",409,"response",body));
    }
    @Test void DR11_openShipperRequestCanSuspendExistingSessionDeniedAndReactivateRestoresLogin() throws Exception {
        var s=scenario();var admin=admin();String shipper=userId(s.shipper());
        String email=expect(200,call("GET","/api/v1/me",null,s.shipper())).get("email").asString();
        expect(200,call("POST",command(shipper,"suspend"),Map.of("rowVersion","0"),admin.session()));
        assertEquals("OPEN",state("shipment_requests",s.request()));
        expect(401,call("GET",search(s),null,s.shipper()));assertTrue(s.shipper().isInvalid());
        expect(401,login(new MockHttpSession(),email,password));
        expect(200,call("POST",command(shipper,"reactivate"),Map.of("rowVersion","1"),admin.session()));
        var restored=new MockHttpSession();expect(200,login(restored,email,password));
        expect(200,call("GET",search(s),null,restored));
        expect(409,call("POST",command(shipper,"reactivate"),Map.of(),admin.session()));
        expect(409,call("POST",command(shipper,"suspend"),Map.of("rowVersion","0"),admin.session()));
        expect(404,call("POST",command("9223372036854775807","suspend"),Map.of(),admin.session()));
        expect(400,call("POST",command(shipper,"suspend"),Map.of("role","ADMINISTRATOR"),admin.session()));
    }
    @Test void BR54_realConcurrentTripCreationAndSuspensionCannotLeaveSuspendedOpenWork() throws Exception {
        var carrier=actor("CARRIER");var admin=admin();String id=userId(carrier);String vehicle=vehicle(carrier);
        var start=new CountDownLatch(1);
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()) {
            var created=executor.submit(()->{start.await();return call("POST","/api/v1/trips",tripBody(vehicle),carrier).getResponse().getStatus();});
            var suspended=executor.submit(()->{start.await();return call("POST",command(id,"suspend"),Map.of(),admin.session()).getResponse().getStatus();});
            start.countDown();int trip=created.get(10,TimeUnit.SECONDS);int suspension=suspended.get(10,TimeUnit.SECONDS);
            assertTrue(trip==201&&suspension==409 || trip==401&&suspension==200,"trip="+trip+",suspend="+suspension);
            assertFalse(state("users",id).equals("SUSPENDED") && jdbc.queryForObject("SELECT COUNT(*) FROM backhaul_trips",Integer.class)>0);
        }
    }
    @Test void BR54_realConcurrentBookingSubmissionAndSuspensionCannotOrphanPendingWork() throws Exception {
        var s=scenario();var admin=admin();String id=userId(s.shipper());String token=publicQuote(s);
        var start=new CountDownLatch(1);
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()) {
            var submitted=executor.submit(()->{start.await();return call("POST","/api/v1/bookings",Map.of("requestId",s.request(),"tripId",s.trip(),"quoteToken",token),s.shipper()).getResponse().getStatus();});
            var suspended=executor.submit(()->{start.await();return call("POST",command(id,"suspend"),Map.of(),admin.session()).getResponse().getStatus();});
            start.countDown();int booking=submitted.get(10,TimeUnit.SECONDS);int suspension=suspended.get(10,TimeUnit.SECONDS);
            assertTrue(booking==201&&suspension==409 || booking==401&&suspension==200,"booking="+booking+",suspend="+suspension);
            assertFalse(state("users",id).equals("SUSPENDED") && jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE status='PENDING'",Integer.class)>0);
        }
    }
}
