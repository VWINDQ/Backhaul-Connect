package com.backhaulconnect;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.booking.infrastructure.BookingInputJson;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.vehicle.domain.VehicleType;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class BookingDomainTest extends CoreDomainFixtures {
    RouteEvidence evidence(){var m=new RouteMetrics(new RouteSource(RouteSource.Kind.FIXTURE,"test","synthetic",null,"booking-domain"),NOW,n("600"),n("605"),n("3600"),List.of(n("900"),n("1800"),n("900")),null,null);return new EligibilityPolicy().evaluate(trip(),request(),m,NOW);}
    FreightQuote quote(){return new FreightQuote(n("1800.00"),NOW,0,0,0,plan().price(),evidence());}
    BookingInputSnapshot input(){return new BookingInputSnapshot(1,2,VehicleType.TRUCK,plan(),requestPlan());}
    Booking booking(){return Booking.pending(1,1,quote(),input(),ActorRef.user(2),NOW);}
    @Test void AC57_64_guardedTransitionsAndImmutableOrderedEvents(){
        var b=booking();b.requireParty(1);b.requireParty(2);b.requireCarrier(1);assertThrows(DomainFailure.class,()->b.requireParty(3));assertThrows(DomainFailure.class,()->b.requireCarrier(2));
        assertThrows(DomainFailure.class,()->b.deliver(ActorRef.user(1),NOW));assertThrows(DomainFailure.class,()->b.pickup(ActorRef.user(1),NOW));b.accept(evidence(),ActorRef.user(1),NOW);assertEquals(NOW,b.acceptedAt());assertEquals(evidence(),b.acceptedEvidence());
        b.pickup(ActorRef.user(1),NOW.plusSeconds(1));assertThrows(DomainFailure.class,()->b.cancel(ActorRef.user(2),BookingReason.SHIPPER_CANCELLED,NOW.plusSeconds(2)));b.startDelivery(ActorRef.user(1),NOW.plusSeconds(2));b.deliver(ActorRef.user(1),NOW.plusSeconds(3));assertEquals(BookingStatus.DELIVERED,b.status());assertEquals(NOW.plusSeconds(3),b.deliveredAt());
        assertEquals(List.of(BookingStatus.PENDING,BookingStatus.ACCEPTED,BookingStatus.PICKED_UP,BookingStatus.IN_TRANSIT,BookingStatus.DELIVERED),b.newEvents().stream().map(BookingStatusEvent::nextStatus).toList());assertThrows(UnsupportedOperationException.class,()->b.newEvents().clear());
        assertThrows(DomainFailure.class,()->b.deliver(ActorRef.user(1),NOW.plusSeconds(4)));assertThrows(DomainFailure.class,()->b.reject(ActorRef.user(1),BookingReason.CARRIER_REJECTED,NOW.plusSeconds(4)));assertThrows(DomainFailure.class,()->b.startDelivery(ActorRef.user(1),NOW.plusSeconds(4)));
        assertEquals(1,b.tripId());assertEquals(1,b.requestId());assertEquals(0,b.rowVersion());assertEquals(NOW,b.createdAt());assertEquals(NOW.plusSeconds(3),b.updatedAt());assertNull(b.id());assertEquals(quote(),b.quote());assertEquals(input(),b.input());
    }
    @Test void AC47_51_terminalRejectionAndCancellationCannotRepeat(){
        var rejected=booking();rejected.reject(ActorRef.user(1),BookingReason.CARRIER_REJECTED,NOW);assertEquals(BookingStatus.REJECTED,rejected.status());assertThrows(DomainFailure.class,()->rejected.cancel(ActorRef.user(2),BookingReason.SHIPPER_CANCELLED,NOW));
        var cancelled=booking();cancelled.cancel(ActorRef.user(2),BookingReason.SHIPPER_CANCELLED,NOW);assertEquals(BookingStatus.CANCELLED,cancelled.status());assertThrows(DomainFailure.class,()->cancelled.cancel(ActorRef.user(2),BookingReason.SHIPPER_CANCELLED,NOW));
        var pending=booking();assertThrows(DomainFailure.class,()->pending.reject(ActorRef.user(1),BookingReason.PLAN_CHANGED,NOW));assertThrows(DomainFailure.class,()->pending.cancel(ActorRef.user(2),BookingReason.EXPIRED,NOW));assertThrows(IllegalStateException.class,()->pending.reject(ActorRef.user(1),BookingReason.CARRIER_REJECTED,NOW.minusSeconds(1)));
        assertThrows(IllegalArgumentException.class,()->pending.reject(ActorRef.user(1),BookingReason.EXPIRED,NOW));assertThrows(IllegalArgumentException.class,()->new ActorRef(ActorRef.Kind.SYSTEM,1L));assertThrows(IllegalArgumentException.class,()->new ActorRef(ActorRef.Kind.USER,null));
        var expired=booking();expired.reject(ActorRef.system(),BookingReason.EXPIRED,NOW);assertEquals(ActorRef.Kind.SYSTEM,expired.newEvents().getLast().actor().kind());assertNull(expired.newEvents().getLast().actor().userId());
    }
    @Test void TC04_11_snapshotRoundTripCanonicalAndLegacyMissingExplicit(){
        var json=new ObjectMapper();var codec=new BookingInputJson(json);String encoded=codec.encode(input());assertEquals(input(),codec.decode(encoded));
        assertThrows(IllegalStateException.class,()->codec.decode(encoded.replace("\"schemaVersion\":\"1.0.0\"","\"schemaVersion\":\"2.0.0\"")));assertThrows(IllegalStateException.class,()->codec.decode(encoded.substring(0,encoded.length()-1)+",\"extra\":true}"));assertEquals("INVALID_STATE",assertThrows(DomainFailure.class,()->codec.decode(null)).code());
        assertTrue(quote().matches(0,0,0,n("1800"),n("5")));assertFalse(quote().matches(1,0,0,n("1800"),n("5")));assertThrows(IllegalArgumentException.class,()->new FreightQuote(n("1801"),NOW,0,0,0,plan().price(),evidence()));
    }
    @Test void committedOutcomeThrowsOnlyWhenCallerUnwraps(){var success=WriteOutcome.success("ok");assertEquals("ok",success.orThrow());var conflict=WriteOutcome.conflict("STALE_QUOTE","changed");assertNotNull(conflict.failure());assertThrows(DomainFailure.class,conflict::orThrow);}
}
