package com.backhaulconnect;

import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.vehicle.domain.*;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.shipment.domain.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class CoreDomainTest extends CoreDomainFixtures {
    @Test void AC08_13_17_capacityImmutableAndExactBounds(){
        var remaining=cap("600","2.4");assertTrue(remaining.contains(cap("600.000","2.400")));assertFalse(remaining.contains(cap("601","1")));assertFalse(remaining.contains(cap("1","3")));
        assertEquals(cap("300","1.2"),remaining.minus(cap("300","1.2")));assertEquals(cap("600","2.4"),remaining);assertEquals(remaining,cap("300","1.2").plus(cap("300","1.2")));
        assertThrows(DomainFailure.class,()->remaining.minus(cap("601","1")));assertThrows(DomainFailure.class,()->cap("0","1").requirePositive());
        assertThrows(DomainFailure.class,()->cap("-1","1"));assertThrows(DomainFailure.class,()->cap("1.0001","1"));assertThrows(DomainFailure.class,()->cap("1000000000","1"));assertThrows(DomainFailure.class,()->new Capacity(null,n("1")));
    }
    @Test void AC07_09_vehicleOwnershipCapabilitiesAndRevisions(){
        var v=new Vehicle(1L,1," demo-1 ",VehicleType.TRUCK,cap("1000","5"),Set.of(CargoCategory.GENERAL),true,0,0);
        assertEquals("DEMO-1",v.licensePlate());assertTrue(v.supports(CargoCategory.GENERAL));assertFalse(v.supports(CargoCategory.AGRICULTURAL));v.requireOwner(1);
        assertEquals("NOT_FOUND",assertThrows(DomainFailure.class,()->v.requireOwner(2)).code());
        v.edit("DEMO-1",v.type(),v.maximum(),v.supported());assertEquals(0,v.contentRevision());
        v.edit("DEMO-2",VehicleType.PICKUP_TRUCK,cap("900","4"),Set.of(CargoCategory.GENERAL,CargoCategory.AGRICULTURAL));assertEquals(1,v.contentRevision());
        v.deactivate();assertFalse(v.active());assertEquals(2,v.contentRevision());assertThrows(DomainFailure.class,v::deactivate);
        assertEquals(1L,v.id());assertEquals(1,v.ownerId());assertEquals(0,v.rowVersion());
        assertThrows(DomainFailure.class,()->new Vehicle(null,1,"X",null,cap("1","1"),Set.of(CargoCategory.GENERAL),true,0,0));
        assertThrows(DomainFailure.class,()->new Vehicle(null,1,"X",VehicleType.TRUCK,cap("1","1"),Set.of(),true,0,0));
        assertThrows(IllegalArgumentException.class,()->new Vehicle(0L,1,"X",VehicleType.TRUCK,cap("1","1"),Set.of(CargoCategory.GENERAL),true,0,0));
    }
    @Test void BR13_locationsAndHalfOpenSchedules(){
        var a=location("A","18.7","99");assertEquals("18.700000",a.latitude().toPlainString());assertTrue(a.samePoint(location("Different label","18.700000","99.000000")));
        assertThrows(DomainFailure.class,()->location("Bad","90.000001","0"));assertThrows(DomainFailure.class,()->location("Bad","0","180.000001"));assertThrows(DomainFailure.class,()->location("Bad","1.0000001","0"));
        assertThrows(DomainFailure.class,()->new Route(a,a));assertThrows(DomainFailure.class,()->new TimeRange(DEPART,DEPART));
        var range=new TimeRange(DEPART,ARRIVE);assertTrue(range.overlaps(new TimeRange(DEPART.plusSeconds(1),ARRIVE.plusSeconds(1))));assertFalse(range.overlaps(new TimeRange(ARRIVE,ARRIVE.plusSeconds(1))));
    }
    @Test void AC13_knownLoadAndPriceCanonicalPolicy(){
        assertEquals("1800.00",plan().price().estimate(n("5.000")).toPlainString());assertEquals("0.02",new PricePolicy(n("0"),n("20")).estimate(n("0.001")).toPlainString());
        assertThrows(DomainFailure.class,()->new PricePolicy(n("-1"),n("1")));assertThrows(DomainFailure.class,()->new PricePolicy(n("1.001"),n("1")));assertThrows(DomainFailure.class,()->new PricePolicy(n("1000000000000"),n("1")));
        assertThrows(DomainFailure.class,()->plan().price().estimate(n("-1")));assertThrows(DomainFailure.class,()->new PricePolicy(n("999999999999.99"),n("9999999999.99")).estimate(n("999999999.999")));
        var p=plan();assertThrows(DomainFailure.class,()->new TripPlan(p.route(),p.schedule(),p.advertised(),p.maxDetourKm(),p.price(),new OriginalLoad(n("500"),null),p.vehicleMaximum()));
        assertThrows(DomainFailure.class,()->new OriginalLoad(n("-1"),null));assertEquals("1.000",new OriginalLoad(n("1"),null).weightKg().toPlainString());
    }
    @Test void BR36_40_tripReservationReleaseOnlyOnceAndNoCompletedReopen(){
        var trip=trip();trip.reserve(cap("300","1.2"),NOW);assertEquals(TripStatus.RESERVED,trip.status());assertEquals(cap("300","1.2"),trip.remaining());
        assertEquals(TripStatus.RESERVED,trip.effectiveStatus(ARRIVE.plusSeconds(1)));assertThrows(DomainFailure.class,()->trip.reserve(cap("1","1"),NOW));
        trip.release(cap("300","1.2"),NOW,true);assertEquals(TripStatus.OPEN,trip.status());assertThrows(DomainFailure.class,()->trip.release(cap("300","1.2"),NOW,true));
        trip.reserve(cap("300","1.2"),NOW);trip.start();assertEquals(TripStatus.IN_PROGRESS,trip.status());trip.complete();assertEquals(TripStatus.COMPLETED,trip.status());
        assertThrows(DomainFailure.class,()->trip.reserve(cap("1","1"),NOW));assertThrows(DomainFailure.class,trip::start);assertThrows(DomainFailure.class,trip::complete);
        assertEquals(1L,trip.id());assertEquals(1,trip.vehicleId());assertEquals(0,trip.rowVersion());assertEquals(0,trip.contentRevision());
    }
    @Test void DR10_releaseUnreadyAndAfterDepartureHasDifferentTerminalOutcomes(){
        var unready=trip();unready.reserve(cap("300","1.2"),NOW);unready.release(cap("300","1.2"),NOW,false);assertEquals(TripStatus.CANCELLED,unready.status());
        var late=trip();late.reserve(cap("300","1.2"),NOW);late.release(cap("300","1.2"),DEPART,true);assertEquals(TripStatus.EXPIRED,late.status());
        var mismatch=trip();mismatch.reserve(cap("300","1.2"),NOW);assertThrows(DomainFailure.class,()->mismatch.release(cap("1","1"),NOW,true));
    }
    @Test void AC20_21_tripEditingCancellationAndExpiryBoundaries(){
        var trip=trip();assertTrue(trip.isOpenAt(DEPART.minusNanos(1000)));assertEquals(TripStatus.EXPIRED,trip.effectiveStatus(DEPART));
        assertThrows(DomainFailure.class,()->trip.expire(NOW));trip.edit(plan(),NOW);assertEquals(0,trip.contentRevision());trip.cancel(NOW);assertEquals(TripStatus.CANCELLED,trip.status());assertThrows(DomainFailure.class,()->trip.cancel(NOW));
        var due=trip();due.expire(DEPART);assertEquals(TripStatus.EXPIRED,due.status());assertThrows(DomainFailure.class,()->due.expire(DEPART));
        var old=plan();var changed=new TripPlan(old.route(),new TimeRange(DEPART.plusSeconds(1),ARRIVE),old.advertised(),old.maxDetourKm(),old.price(),old.originalLoad(),old.vehicleMaximum());var editable=trip();editable.edit(changed,NOW);assertEquals(1,editable.contentRevision());
        assertThrows(DomainFailure.class,()->trip().edit(plan(),ARRIVE));assertThrows(DomainFailure.class,()->new BackhaulTrip(null,1,plan(),cap("700","3"),TripStatus.OPEN,0,0));
    }
    @Test void AC16_17_19_requestLifecycleAndTerminalGuards(){
        var request=request();request.requireOwner(2);assertThrows(DomainFailure.class,()->request.requireOwner(3));request.markPending(NOW);assertEquals(RequestStatus.PENDING_BOOKING,request.status());assertThrows(DomainFailure.class,()->request.edit(requestPlan(),NOW));
        request.markBooked(NOW);assertEquals(RequestStatus.BOOKED,request.effectiveStatus(ARRIVE.plusSeconds(1)));request.markInTransit();request.complete();assertEquals(RequestStatus.COMPLETED,request.status());
        assertThrows(DomainFailure.class,request::complete);assertThrows(DomainFailure.class,()->request.reopenOrExpire(NOW));assertThrows(DomainFailure.class,()->request.cancel(NOW));
        assertEquals(1L,request.id());assertEquals(2,request.shipperId());assertEquals(0,request.rowVersion());assertEquals(0,request.contentRevision());
    }
    @Test void DR08_42_requestWindowInclusiveThenExpiryAndReopen(){
        var p=requestPlan();var latest=p.window().latestPickupAt();var request=request();assertTrue(request.isOpenAt(latest));assertEquals(RequestStatus.EXPIRED,request.effectiveStatus(latest.plusNanos(1000)));
        request.markPending(NOW);request.reopenOrExpire(NOW);assertEquals(RequestStatus.OPEN,request.status());request.markPending(NOW);request.markBooked(NOW);request.reopenOrExpire(latest.plusNanos(1000));assertEquals(RequestStatus.EXPIRED,request.status());
        var pending=request();pending.markPending(NOW);pending.expire(latest.plusNanos(1000));assertEquals(RequestStatus.EXPIRED,pending.status());
        assertThrows(DomainFailure.class,()->request().expire(NOW));assertThrows(DomainFailure.class,()->request().markPending(latest.plusNanos(1000)));
        var editable=request();editable.edit(requestPlan(),NOW);assertEquals(0,editable.contentRevision());editable.cancel(NOW);assertEquals(RequestStatus.CANCELLED,editable.status());
        var invalid=requestPlan();assertThrows(DomainFailure.class,()->new ShipmentPlan(invalid.cargo(),invalid.pickup(),invalid.pickup(),invalid.window(),invalid.budgetThb(),invalid.maxDetourKm()));
        assertThrows(DomainFailure.class,()->new PickupWindow(DEPART,DEPART,DEPART));assertThrows(DomainFailure.class,()->new Cargo("X",CargoCategory.GENERAL,cap("0","1")));
    }
}
