package com.backhaulconnect;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.vehicle.domain.*;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.shipment.domain.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
abstract class CoreDomainFixtures {
    static final Instant NOW=Instant.parse("2026-12-01T00:00:00Z"), DEPART=Instant.parse("2026-12-10T01:00:00Z"), ARRIVE=Instant.parse("2026-12-10T15:00:00Z");
    BigDecimal n(String s){return new BigDecimal(s);}
    Capacity cap(String w,String v){return new Capacity(n(w),n(v));}
    Location location(String label,String lat,String lon){return new Location(label,n(lat),n(lon));}
    TripPlan plan(){return new TripPlan(new Route(location("Synthetic A","18.7","99"),location("Synthetic B","13.7","100.5")),new TimeRange(DEPART,ARRIVE),cap("600","2.4"),n("50.000"),new PricePolicy(n("1700.00"),n("20.00")),null,cap("1000","5"));}
    BackhaulTrip trip(){return new BackhaulTrip(1L,1,plan(),cap("600","2.4"),TripStatus.OPEN,0,0);}
    ShipmentPlan requestPlan(){return new ShipmentPlan(new Cargo("Synthetic cargo",CargoCategory.GENERAL,cap("300","1.2")),location("Synthetic pickup","18.5","99.1"),location("Synthetic dropoff","13.8","100.6"),new PickupWindow(DEPART,DEPART.plusSeconds(10800),ARRIVE.minusSeconds(3600)),n("2500.00"),n("50.000"));}
    ShipmentRequest request(){return new ShipmentRequest(1L,2,requestPlan(),RequestStatus.OPEN,0,0);}
}
