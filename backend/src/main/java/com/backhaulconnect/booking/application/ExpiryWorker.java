package com.backhaulconnect.booking.application;
import com.backhaulconnect.shared.application.DomainWrites;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shipment.domain.RequestRepository;
import com.backhaulconnect.trip.domain.TripRepository;
import org.springframework.stereotype.Service;
import java.time.Clock;
@Service
public final class ExpiryWorker {
    private final BookingExpiry expiry;private final DomainWrites writes;private final TripRepository trips;private final RequestRepository requests;private final Clock clock;
    public ExpiryWorker(BookingExpiry expiry,DomainWrites writes,TripRepository trips,RequestRepository requests,Clock clock){this.expiry=expiry;this.writes=writes;this.trips=trips;this.requests=requests;this.clock=clock;}
    public int runBatch(){
        var now=Checks.now(clock);var dueTrips=trips.findDue(now,100);var dueRequests=requests.findDue(now,100);int changed=0;
        for(var trip:dueTrips)if(writes.execute(()->expiry.expireTrip(trip.id(),Checks.now(clock))))changed++;
        for(var request:dueRequests)if(writes.execute(()->expiry.expireRequest(request.id(),Checks.now(clock))))changed++;return changed;
    }
}
