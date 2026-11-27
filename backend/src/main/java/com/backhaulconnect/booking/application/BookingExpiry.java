package com.backhaulconnect.booking.application;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.shared.application.StatusAudit;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.trip.domain.*;
import org.springframework.stereotype.Service;
import java.time.Instant;
/** Internal guarded operations. Caller owns the DomainWrites transaction. */
@Service
public final class BookingExpiry implements com.backhaulconnect.shared.application.ResourceExpiry {
    private final BookingRepository bookings;private final TripRepository trips;private final RequestRepository requests;private final StatusAudit audit;
    public BookingExpiry(BookingRepository bookings,TripRepository trips,RequestRepository requests,StatusAudit audit){this.bookings=bookings;this.trips=trips;this.requests=requests;this.audit=audit;}
    public boolean expireTrip(long id,Instant now){
        var trip=trips.findById(id).orElseThrow();if(trip.status()!=TripStatus.OPEN || trip.effectiveStatus(now)!=TripStatus.EXPIRED)return false;
        trip.expire(now);trips.save(trip);audit.changed("TRIP",id,"OPEN","EXPIRED",null,"EXPIRED",now);
        for(var b:bookings.pendingForTrip(id)){b.reject(ActorRef.system(),BookingReason.EXPIRED,now);bookings.save(b);var request=requests.findById(b.requestId()).orElseThrow();var before=request.status();request.reopenOrExpire(now);requests.save(request);audit.changed("REQUEST",request.id(),before.name(),request.status().name(),null,"EXPIRED",now);}return true;
    }
    public boolean expireRequest(long id,Instant now){
        var request=requests.findById(id).orElseThrow();if((request.status()!=RequestStatus.OPEN && request.status()!=RequestStatus.PENDING_BOOKING) || request.effectiveStatus(now)!=RequestStatus.EXPIRED)return false;
        for(var b:bookings.pendingForRequest(id)){b.reject(ActorRef.system(),BookingReason.EXPIRED,now);bookings.save(b);}
        var before=request.status();request.expire(now);requests.save(request);audit.changed("REQUEST",id,before.name(),"EXPIRED",null,"EXPIRED",now);return true;
    }
    public boolean expireVehicleWork(long vehicle,Instant now){boolean changed=false;for(var trip:trips.findForVehicle(vehicle)){changed=expireTrip(trip.id(),now)||changed;for(var b:bookings.pendingForTrip(trip.id()))changed=expireRequest(b.requestId(),now)||changed;}return changed;}
    public boolean expire(long trip,long request,Instant now){boolean changed=expireTrip(trip,now);return expireRequest(request,now)||changed;}
}
