package com.backhaulconnect.booking.application;
import com.backhaulconnect.account.application.AccountAccess;
import com.backhaulconnect.account.domain.Permission;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.shared.application.DomainWrites;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.trip.domain.*;
import org.springframework.stereotype.Service;
import java.time.Clock;
@Service
public final class TrackingService {
    public enum Action {PICKUP,START_DELIVERY,DELIVER}
    private final BookingRepository bookings;private final TripRepository trips;private final RequestRepository requests;private final AccountAccess access;private final DomainWrites writes;private final Clock clock;
    public TrackingService(BookingRepository bookings,TripRepository trips,RequestRepository requests,AccountAccess access,DomainWrites writes,Clock clock){this.bookings=bookings;this.trips=trips;this.requests=requests;this.access=access;this.writes=writes;this.clock=clock;}
    public Booking update(long id,Long version,Action action){return writes.execute(()->{
        var actor=access.require(Permission.UPDATE_SHIPMENT);if(!bookings.visibleTo(id,actor.id()))throw new DomainFailure("NOT_FOUND","Resource not found");var b=bookings.findById(id).orElseThrow();b.requireCarrier(actor.id());if(version!=null)Checks.version(version,b.rowVersion());
        var trip=trips.findById(b.tripId()).orElseThrow();var request=requests.findById(b.requestId()).orElseThrow();var now=Checks.now(clock);var auditActor=ActorRef.user(actor.id());
        switch(action){
            case PICKUP -> {b.pickup(auditActor,now);trip.start();request.markInTransit();trips.save(trip);requests.save(request);}
            case START_DELIVERY -> {b.startDelivery(auditActor,now);if(trip.status()!=TripStatus.IN_PROGRESS || request.status()!=RequestStatus.IN_TRANSIT)throw new IllegalStateException("Inconsistent active shipment");}
            case DELIVER -> {b.deliver(auditActor,now);trip.complete();request.complete();trips.save(trip);requests.save(request);}
        }
        return bookings.save(b);
    });}
}
