package com.backhaulconnect;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.booking.application.BookingValidation;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.booking.infrastructure.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.vehicle.domain.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BookingValidationTest extends CoreDomainFixtures {
    final ObjectMapper json=new ObjectMapper();
    final EligibilityPolicy policy=new EligibilityPolicy();
    RouteMetrics metrics(String original,String newer){return new RouteMetrics(new RouteSource(RouteSource.Kind.FIXTURE,"test-provider","synthetic-driving",null,"validation-case"),NOW,n(original),n(newer),n("3600"),List.of(n("900"),n("1800"),n("900")),null,null);}
    Vehicle vehicle(){return new Vehicle(1L,1,"SYNTHETIC",VehicleType.TRUCK,cap("1000","5"),Set.of(CargoCategory.GENERAL),true,0,0);}
    User user(long id,Role role){return User.restore(id,"Synthetic user","synthetic"+id+"@example.test","+66812345678","synthetic hash",AccountStatus.ACTIVE,0,role);}
    ShipmentRequest withWindow(Instant earliest,Instant latest,Instant deadline){var p=requestPlan();return new ShipmentRequest(1L,2,new ShipmentPlan(p.cargo(),p.pickup(),p.dropoff(),new PickupWindow(earliest,latest,deadline),p.budgetThb(),p.maxDetourKm()),RequestStatus.OPEN,0,0);}
    @Test void TC02_originalAndNewAreRoundedBeforeDetourAndCost(){
        var rounded=metrics("1.0004","1.0005");assertEquals(n("1.000"),rounded.originalDistanceKm());assertEquals(n("1.001"),rounded.newDistanceKm());assertEquals(n("0.001"),rounded.detourKm());
        assertEquals(n("0.02"),new CostCalculator().estimate(new PricePolicy(n("0"),n("20")),rounded));assertEquals(n("0.000"),metrics("2","1").detourKm());
        assertThrows(DomainFailure.class,()->metrics("-1","1"));assertThrows(DomainFailure.class,()->metrics("999999999.9995","1"));
        assertThrows(DomainFailure.class,()->new RouteMetrics(rounded.source(),NOW,n("1"),n("2"),n("1"),List.of(n("1"),n("2")),null,null));
    }
    @Test void TC10_waitingHandlingAndInclusiveWindowBoundaries(){
        var earliest=DEPART.plusSeconds(3600);var pickupComplete=earliest.plusSeconds(900);var delivered=pickupComplete.plusSeconds(1800+900);var end=delivered.plusSeconds(900);
        var request=withWindow(earliest,earliest,delivered);var p=plan();var trip=new BackhaulTrip(1L,1,new TripPlan(p.route(),new TimeRange(DEPART,end),p.advertised(),p.maxDetourKm(),p.price(),null,p.vehicleMaximum()),p.advertised(),TripStatus.OPEN,0,0);
        var e=policy.evaluate(trip,request,metrics("600","605"),NOW);assertEquals(earliest,e.etas().pickupStartAt());assertEquals(pickupComplete,e.etas().pickupCompleteAt());assertEquals(delivered,e.etas().deliveryCompleteAt());assertEquals(end,e.etas().tripArrivalAt());
        var late=withWindow(DEPART,DEPART.plusSeconds(899),ARRIVE);assertThrows(DomainFailure.class,()->policy.evaluate(trip(),late,metrics("600","605"),NOW));
        var deadline=withWindow(DEPART,DEPART.plusSeconds(3600),DEPART.plusSeconds(4499));assertThrows(DomainFailure.class,()->policy.evaluate(trip(),deadline,metrics("600","605"),NOW));
        var shortTrip=new BackhaulTrip(1L,1,new TripPlan(p.route(),new TimeRange(DEPART,DEPART.plusSeconds(5399)),p.advertised(),p.maxDetourKm(),p.price(),null,p.vehicleMaximum()),p.advertised(),TripStatus.OPEN,0,0);assertThrows(DomainFailure.class,()->policy.evaluate(shortTrip,request(),metrics("600","605"),NOW));
    }
    @Test void AC44_45_allHardConstraintsApplyBeforeRoutes(){
        policy.basic(trip(),request(),vehicle(),user(1,Role.CARRIER),user(2,Role.SHIPPER),NOW,false);
        assertThrows(DomainFailure.class,()->policy.basic(trip(),request(),vehicle(),user(1,Role.CARRIER),user(2,Role.SHIPPER),DEPART,false));
        var inactive=vehicle();inactive.deactivate();assertThrows(DomainFailure.class,()->policy.basic(trip(),request(),inactive,user(1,Role.CARRIER),user(2,Role.SHIPPER),NOW,false));
        var suspended=user(1,Role.CARRIER);suspended.suspend();assertThrows(DomainFailure.class,()->policy.basic(trip(),request(),vehicle(),suspended,user(2,Role.SHIPPER),NOW,false));
        assertThrows(DomainFailure.class,()->policy.basic(trip(),request(),vehicle(),user(3,Role.CARRIER),user(2,Role.SHIPPER),NOW,false));
        var pending=request();pending.markPending(NOW);policy.basic(trip(),pending,vehicle(),user(1,Role.CARRIER),user(2,Role.SHIPPER),NOW,true);assertThrows(DomainFailure.class,()->policy.basic(trip(),pending,vehicle(),user(1,Role.CARRIER),user(2,Role.SHIPPER),NOW,false));
        var agriculture=new Vehicle(1L,1,"X",VehicleType.TRUCK,cap("1000","5"),Set.of(CargoCategory.AGRICULTURAL),true,0,0);assertThrows(DomainFailure.class,()->policy.basic(trip(),request(),agriculture,user(1,Role.CARRIER),user(2,Role.SHIPPER),NOW,false));
        assertThrows(DomainFailure.class,()->policy.evaluate(trip(),request(),metrics("600","651"),NOW));assertThrows(DomainFailure.class,()->policy.evaluate(trip(),request(),metrics("600","641"),NOW));
        assertEquals(n("2500.00"),policy.amount(trip(),metrics("600","640")));policy.evaluate(trip(),request(),metrics("600","640"),NOW);
    }
    @Test void TC03_routeEvidenceRoundTripStrictnessAndActualSchemaArtifact() throws Exception {
        var codec=new RouteEvidenceJson(json);var evidence=policy.evaluate(trip(),request(),metrics("600","605"),NOW);var encoded=codec.encode(evidence);assertEquals(evidence,codec.decode(encoded));
        assertTrue(json.readTree(encoded).get("fixture").asBoolean());assertTrue(json.readTree(encoded).get("newGeometry").isNull());
        for(String tampered:List.of(encoded.replace("\"5.000\"","\"6.000\""),encoded.replace("\"fixture\":true","\"fixture\":false"),encoded.replace("\"schemaVersion\":\"1.0.0\"","\"schemaVersion\":\"2.0.0\""),encoded.replace("\"originalDistanceKm\":\"600.000\"","\"originalDistanceKm\":600"),encoded.substring(0,encoded.length()-1)+",\"secret\":\"x\"}"))assertThrows(IllegalStateException.class,()->codec.decode(tampered));
        var source=new RouteSource(RouteSource.Kind.LIVE,"unconnected-provider","driving",null,null);var fixture=metrics("600","605");var geometry=new Geometry(List.of(List.of(n("99"),n("18.7")),List.of(n("100.5"),n("13.7"))));var live=new RouteMetrics(source,NOW,fixture.originalDistanceKm(),fixture.newDistanceKm(),fixture.originalDurationSeconds(),fixture.legDurationsSeconds(),geometry,geometry);
        var liveEncoded=codec.encode(policy.evaluate(trip(),request(),live,NOW));assertEquals(geometry,codec.decode(liveEncoded).metrics().newGeometry());
        // LIVE is schema serialization coverage only, not actual routing evidence.
        Path directory=Path.of("target/route-schema-examples");Files.createDirectories(directory);Files.writeString(directory.resolve("fixture.json"),encoded);Files.writeString(directory.resolve("live-structural-example.json"),liveEncoded);
        assertThrows(DomainFailure.class,()->new RouteSource(RouteSource.Kind.LIVE,"p","p",null,"fake"));assertThrows(DomainFailure.class,()->new RouteSource(RouteSource.Kind.FIXTURE,"p","p",null,null));
        assertThrows(DomainFailure.class,()->new Geometry(List.of(List.of(n("181"),n("0")),List.of(n("1"),n("1")))));
        assertThrows(DomainFailure.class,()->new RouteEvidence(evidence.metrics(),evidence.etas(),NOW.minusSeconds(1)));
        assertThrows(DomainFailure.class,()->new RouteEvidence(evidence.metrics(),new RouteEtas(DEPART,DEPART,DEPART,DEPART,DEPART),NOW));
    }
    QuoteClaims claims(){return new QuoteClaims(2,1,1,0,0,0,n("1800.00"),n("5.000"),NOW,NOW.plusSeconds(600),UUID.randomUUID().toString());}
    @Test void TC11_signedQuoteActorExpiryMaterialRevisionsAndTamper(){
        String secret=Base64.getEncoder().encodeToString(new SecureRandom().generateSeed(32));var signer=new HmacQuoteSigner(secret,json);var c=claims();var token=signer.sign(c);assertEquals(c,signer.verify(token));
        c.requireFor(2,1,1,NOW.plusSeconds(599));assertThrows(DomainFailure.class,()->c.requireFor(2,1,1,NOW.plusSeconds(600)));assertThrows(DomainFailure.class,()->c.requireFor(3,1,1,NOW));assertThrows(DomainFailure.class,()->c.requireFor(2,2,1,NOW));assertThrows(DomainFailure.class,()->c.requireFor(2,1,2,NOW));assertThrows(DomainFailure.class,()->c.requireFor(2,1,1,NOW.minusSeconds(1)));
        assertTrue(c.matches(0,0,0,n("1800"),n("5")));assertFalse(c.matches(1,0,0,n("1800"),n("5")));assertFalse(c.matches(0,1,0,n("1800"),n("5")));assertFalse(c.matches(0,0,1,n("1800"),n("5")));assertFalse(c.matches(0,0,0,n("1801"),n("5")));assertFalse(c.matches(0,0,0,n("1800"),n("6")));
        for(String invalid:List.of("",token.substring(1),token+"=","x".repeat(8193),token.replaceFirst(".","!"),"a.b.c"))assertEquals("STALE_QUOTE",assertThrows(DomainFailure.class,()->signer.verify(invalid)).code());
        var other=new HmacQuoteSigner(Base64.getEncoder().encodeToString(new SecureRandom().generateSeed(32)),json);assertThrows(DomainFailure.class,()->other.verify(token));
        assertThrows(IllegalStateException.class,()->new HmacQuoteSigner("",json));assertThrows(IllegalStateException.class,()->new HmacQuoteSigner("invalid base64",json));
        var decoded=new String(Base64.getUrlDecoder().decode(token.split("\\.")[0]),StandardCharsets.UTF_8);assertFalse(decoded.contains("latitude"));assertFalse(decoded.contains("phone"));assertFalse(decoded.contains("password"));
    }
    @Test void TC11_signedWrongPurposeUnknownFieldsAndWrongTypesRejected() throws Exception {
        byte[] key=new SecureRandom().generateSeed(32);var signer=new HmacQuoteSigner(Base64.getEncoder().encodeToString(key),json);String good=new String(Base64.getUrlDecoder().decode(signer.sign(claims()).split("\\.")[0]),StandardCharsets.UTF_8);
        for(String payload:List.of(good.replace("BOOKING_SUBMIT","LOGIN"),good.replace("\"actorId\":\"2\"","\"actorId\":2"),good.substring(0,good.length()-1)+",\"extra\":true}",good.replace("\"actorId\":\"2\"","\"actorId\":\"02\""),good.replace("\"amountThb\":\"1800.00\"","\"amountThb\":\"1800.001\""))){var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key,"HmacSHA256"));var bytes=payload.getBytes(StandardCharsets.UTF_8);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)+"."+Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(bytes));assertThrows(DomainFailure.class,()->signer.verify(token));}
    }
    @Test void routeUnavailableIsExplicitAndBookingValidationHasNoExternalWorkUnderGuard(){
        assertEquals("ROUTING_UNAVAILABLE",assertThrows(DomainFailure.class,()->new UnavailableRoutingService().compare(plan().route().origin(),requestPlan().pickup(),requestPlan().dropoff(),plan().route().destination())).code());
        var signer=new HmacQuoteSigner(Base64.getEncoder().encodeToString(new SecureRandom().generateSeed(32)),json);var validation=new BookingValidation((a,b,c,d)->metrics("600","605"),signer,Clock.fixed(NOW,ZoneOffset.UTC));
        org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(true);
        try{assertThrows(IllegalStateException.class,()->validation.route(trip(),request()));}finally{org.springframework.transaction.support.TransactionSynchronizationManager.setActualTransactionActive(false);}
        validation.basic(trip(),request(),vehicle(),user(1,Role.CARRIER),user(2,Role.SHIPPER),false);var result=validation.route(trip(),request());String token=validation.issue(2,trip(),request(),vehicle(),result);assertEquals(n("1800.00"),validation.verify(token,2,1,1).amountThb());
    }
}
