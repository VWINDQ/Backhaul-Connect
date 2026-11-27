package com.backhaulconnect;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
abstract class CoreHttpSupport extends HttpIntegrationSupport {
    MockHttpSession actor(String role) throws Exception {
        var session=new MockHttpSession();var email=UUID.randomUUID()+"@example.test";
        assertEquals(201,register(session,email,role).getResponse().getStatus());
        assertEquals(200,login(session,email,password).getResponse().getStatus());return session;
    }
    MvcResult call(String method,String path,Map<String,Object> body,MockHttpSession session) throws Exception {
        var builder=request(HttpMethod.valueOf(method),path).session(session);
        if(body!=null){var token=csrf(session);builder.header(token.header(),token.token()).contentType("application/json").content(json.writeValueAsString(body));}
        return mvc.perform(builder).andReturn();
    }
    JsonNode expect(int status,MvcResult response) throws Exception {
        assertEquals(status,response.getResponse().getStatus(),response.getResponse().getContentAsString());
        return json.readTree(response.getResponse().getContentAsString());
    }
    Map<String,Object> capacity(String weight,String volume){return Map.of("weightKg",weight,"volumeM3",volume);}
    Map<String,Object> location(String label,String lat,String lon){return Map.of("label",label,"latitude",lat,"longitude",lon);}
    Map<String,Object> vehicleBody(){return new HashMap<>(Map.of("licensePlate","SYNTHETIC-"+UUID.randomUUID().toString().substring(0,8),"vehicleType","TRUCK","maximumCapacity",capacity("1000","5"),"supportedCargo",List.of("GENERAL","AGRICULTURAL")));}
    String vehicle(MockHttpSession session) throws Exception {return expect(201,call("POST","/api/v1/vehicles",vehicleBody(),session)).get("id").asString();}
    Map<String,Object> tripBody(String vehicle){return new HashMap<>(Map.of("vehicleId",vehicle,"origin",location("Synthetic origin","18.7","99"),"destination",location("Synthetic destination","13.7","100.5"),"departureAt","2026-12-10T01:00:00Z","latestArrivalAt","2026-12-10T15:00:00Z","advertisedCapacity",capacity("600","2.4"),"maxDetourKm","50","basePriceThb","1700","detourRateThbPerKm","20"));}
    Map<String,Object> requestBody(){return new HashMap<>(Map.of("cargo",Map.of("name","Synthetic cargo","category","GENERAL","capacity",capacity("300","1.2"),"requiresTemperatureControl",false,"isHazardous",false),"pickup",location("Synthetic pickup","18.5","99.1"),"dropoff",location("Synthetic dropoff","13.8","100.6"),"earliestPickupAt","2026-12-10T01:00:00Z","latestPickupAt","2026-12-10T04:00:00Z","deliveryDeadlineAt","2026-12-10T14:00:00Z","budgetThb","2500","maxDetourKm","50"));}
}
