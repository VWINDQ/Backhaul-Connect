package com.backhaulconnect;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
class ApiContractHttpIT extends BookingHttpSupport {
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;
    final List<Map<String,Object>> examples=new ArrayList<>();
    void capture(String name,String requestSchema,Map<String,Object> request,String responseSchema,MvcResult result) throws Exception {
        assertTrue(result.getResponse().getStatus()<300,result.getResponse().getContentAsString());assertEquals("no-store",result.getResponse().getHeader("Cache-Control"));var example=new LinkedHashMap<String,Object>();example.put("name",name);example.put("requestSchema",requestSchema);example.put("request",request);example.put("responseSchema",responseSchema);example.put("response",json.readTree(result.getResponse().getContentAsString()));examples.add(example);
    }
    Object normalized(tools.jackson.databind.JsonNode node) {
        if(node.isObject()){var map=new TreeMap<String,Object>();node.properties().forEach(e->{
            if(e.getKey().equals("required") && e.getValue().isEmpty())return;
            if((e.getKey().equals("required") || e.getKey().equals("enum")) && e.getValue().isArray()) {
                var values=new ArrayList<String>();e.getValue().forEach(v->values.add(v.toString()));Collections.sort(values);map.put(e.getKey(),values);
            } else map.put(e.getKey(),normalized(e.getValue()));
        });return map;}
        if(node.isArray()){var values=new ArrayList<Object>();node.forEach(v->values.add(normalized(v)));return values;}
        return node;
    }
    @Test void publishedOpenApiMatchesEveryImplementedMappingAndActualResponses() throws Exception {
        var s=scenario();var spec=expect(200,mvc.perform(get("/v3/api-docs").session(s.carrier())).andReturn());assertEquals("3.1.0",spec.get("openapi").asString());
        var pathMethods=new TreeSet<String>();for(var entry:mappings.getHandlerMethods().entrySet())for(var path:entry.getKey().getPatternValues())if(path.startsWith("/api/v1"))for(var method:entry.getKey().getMethodsCondition().getMethods())pathMethods.add(method.name().toLowerCase(Locale.ROOT)+" "+path);
        var described=new TreeSet<String>();spec.get("paths").properties().forEach(entry->entry.getValue().properties().forEach(operation->described.add(operation.getKey()+" "+entry.getKey())));assertEquals(pathMethods,described);assertEquals(42,described.size());
        try(var input=getClass().getResourceAsStream("/openapi/phase4.json")){var baseline=json.readTree(input);baseline.get("components").get("schemas").properties().forEach(e->assertEquals(normalized(e.getValue()),normalized(spec.get("components").get("schemas").get(e.getKey())),e.getKey()));baseline.get("paths").properties().forEach(e->assertEquals(normalized(e.getValue()),normalized(spec.get("paths").get(e.getKey())),e.getKey()));}
        Path directory=Path.of("target/api-contract");Files.createDirectories(directory);Files.writeString(directory.resolve("openapi.json"),json.writerWithDefaultPrettyPrinter().writeValueAsString(spec));
        capture("profile",null,null,"UserView",call("GET","/api/v1/me",null,s.carrier()));
        capture("vehicle",null,null,"VehicleView",call("GET","/api/v1/vehicles/"+s.vehicle(),null,s.carrier()));
        capture("trip",null,null,"TripView",call("GET","/api/v1/trips/"+s.trip(),null,s.carrier()));
        capture("request",null,null,"RequestView",call("GET","/api/v1/requests/"+s.request(),null,s.shipper()));
        var vehicleInput=vehicleBody();var vehicleCreated=call("POST","/api/v1/vehicles",vehicleInput,s.carrier());capture("create-vehicle","VehicleInput",vehicleInput,"VehicleView",vehicleCreated);
        var vehicleId=json.readTree(vehicleCreated.getResponse().getContentAsString()).get("id").asString();var tripInput=tripBody(vehicleId);var tripCreated=call("POST","/api/v1/trips",tripInput,s.carrier());capture("create-trip","TripInput",tripInput,"TripView",tripCreated);var tripId=json.readTree(tripCreated.getResponse().getContentAsString()).get("id").asString();
        var knownLoad=Map.<String,Object>of("rowVersion","0","originalLoad",Map.of("weightKg","100"));capture("known-load","TripPatch",knownLoad,"TripView",call("PATCH","/api/v1/trips/"+tripId,knownLoad,s.carrier()));
        var clearLoad=new LinkedHashMap<String,Object>();clearLoad.put("rowVersion","1");clearLoad.put("originalLoad",null);var cleared=call("PATCH","/api/v1/trips/"+tripId,clearLoad,s.carrier());capture("clear-load","TripPatch",clearLoad,"TripView",cleared);assertTrue(json.readTree(cleared.getResponse().getContentAsString()).at("/originalLoad/weightKg").isNull());
        var shipmentInput=requestBody();capture("create-request","RequestInput",shipmentInput,"RequestView",call("POST","/api/v1/requests",shipmentInput,s.shipper()));
        var registerInput=Map.<String,Object>of("name","Synthetic contract","email","contract@example.invalid","password",password,"phone","081-234-5678","role","SHIPPER");var newSession=new MockHttpSession();capture("register","RegisterInput",registerInput,"UserView",call("POST","/api/v1/auth/register",registerInput,newSession));
        var loginInput=Map.<String,Object>of("email","contract@example.invalid","password",password);capture("login","LoginInput",loginInput,"UserView",call("POST","/api/v1/auth/login",loginInput,newSession));
        var invalidId=call("GET","/api/v1/vehicles/invalid",null,s.carrier());expect(400,invalidId);examples.add(Map.of("name","safe-error","responseSchema","ErrorBody","response",json.readTree(invalidId.getResponse().getContentAsString())));

        String token=quote(s.request(),s.trip());var submitBody=Map.<String,Object>of("requestId",s.request(),"tripId",s.trip(),"quoteToken",token);var submitted=call("POST","/api/v1/bookings",submitBody,s.shipper());capture("pending-shipper","BookingSubmit",submitBody,"BookingView",submitted);String id=json.readTree(submitted.getResponse().getContentAsString()).get("id").asString();
        capture("pending-carrier",null,null,"BookingView",call("GET","/api/v1/bookings/"+id,null,s.carrier()));
        capture("accept","VersionCommand",Map.of(),"BookingView",call("POST","/api/v1/bookings/"+id+"/accept",Map.of(),s.carrier()));
        capture("pickup","VersionCommand",Map.of(),"BookingView",call("POST","/api/v1/bookings/"+id+"/pickup",Map.of(),s.carrier()));
        capture("start-delivery","VersionCommand",Map.of(),"BookingView",call("POST","/api/v1/bookings/"+id+"/start-delivery",Map.of(),s.carrier()));
        capture("deliver","VersionCommand",Map.of(),"BookingView",call("POST","/api/v1/bookings/"+id+"/deliver",Map.of(),s.carrier()));
        capture("history",null,null,"StatusEventPage",call("GET","/api/v1/bookings/"+id+"/history",null,s.shipper()));
        for(var pair:List.of(new String[]{"vehicles","VehiclePage"},new String[]{"trips","TripPage"},new String[]{"requests","RequestPage"},new String[]{"bookings","BookingPage"}))capture(pair[0]+"-page",null,null,pair[1],call("GET","/api/v1/"+pair[0],null,pair[0].equals("requests")?s.shipper():s.carrier()));
        // Canonical examples are synthetic; omit the signed token from persisted test evidence.
        examples.stream().filter(e->e.get("request") instanceof Map).forEach(e->{var request=new LinkedHashMap<>((Map<String,Object>)e.get("request"));if(request.containsKey("quoteToken"))request.put("quoteToken","<redacted-signed-fixture-token>");if(request.containsKey("password"))request.put("password","<redacted-fixture-password>");e.put("request",request);});
        Files.writeString(directory.resolve("examples.json"),json.writerWithDefaultPrettyPrinter().writeValueAsString(examples));
        expect(409,call("GET","/api/v1/requests/"+s.request()+"/matches",null,s.shipper()));
    }
    @Test void protocolErrorsUseSafeEnvelopeAndNoStore() throws Exception {
        var carrier=actor("CARRIER");var token=csrf(carrier);var wrongMedia=mvc.perform(post("/api/v1/vehicles").session(carrier).header(token.header(),token.token()).contentType("text/plain").content("synthetic")).andReturn();
        assertEquals("UNSUPPORTED_MEDIA_TYPE",expect(415,wrongMedia).get("code").asString());var wrongMethod=call("PUT","/api/v1/vehicles",Map.of(),carrier);assertEquals("METHOD_NOT_ALLOWED",expect(405,wrongMethod).get("code").asString());assertNotNull(wrongMethod.getResponse().getHeader("Allow"));
        var malformed=expect(400,call("GET","/api/v1/trips?page=invalid",null,carrier));assertEquals("VALIDATION_ERROR",malformed.get("code").asString());assertTrue(malformed.get("fieldErrors").isArray());assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM vehicles",Integer.class));
    }
    @Test void administratorCannotBypassPhase4PartyPrivacyOrCommands() throws Exception {
        var s=scenario();String id=submit(s);String email="admin-fixture@example.invalid";var hash=passwords.hash(password);
        var fixture=com.backhaulconnect.account.domain.User.restore(null,"Synthetic admin",email,"+66812345678",hash,com.backhaulconnect.account.domain.AccountStatus.ACTIVE,0,com.backhaulconnect.account.domain.Role.ADMINISTRATOR);
        var writes=context.getBean(com.backhaulconnect.shared.application.DomainWrites.class);var accounts=context.getBean(com.backhaulconnect.account.domain.AccountRepository.class);writes.execute(()->accounts.save(fixture));
        var admin=new MockHttpSession();assertEquals(200,login(admin,email,password).getResponse().getStatus());
        for(String path:List.of("/api/v1/bookings","/api/v1/bookings/"+id,"/api/v1/bookings/"+id+"/history","/api/v1/vehicles/"+s.vehicle(),"/api/v1/requests/"+s.request()))expect(403,call("GET",path,null,admin));
        for(String command:List.of("accept","reject","cancel","pickup","start-delivery","deliver"))expect(403,call("POST","/api/v1/bookings/"+id+"/"+command,Map.of(),admin));
        assertEquals("PENDING",state("bookings",id));assertEquals("600.000",weight(s.trip()));assertEquals(1,events(id));
        assertEquals(401,mvc.perform(get("/api/v1/bookings/"+id)).andReturn().getResponse().getStatus());
    }

}
