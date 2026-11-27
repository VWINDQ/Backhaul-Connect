package com.backhaulconnect.booking.application;
import com.backhaulconnect.account.application.AccountAccess;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.shared.application.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.vehicle.domain.*;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.List;

@Service
public final class BookingService {
    private record Context(User actor,BackhaulTrip trip,ShipmentRequest request,Vehicle vehicle,User carrier,User shipper) {}
    private record Prepared(Context context,Booking booking) {}
    private final BookingRepository bookings;private final TripRepository trips;private final RequestRepository requests;private final VehicleRepository vehicles;private final AccountRepository accounts;
    private final AccountAccess access;private final DomainWrites writes;private final BookingValidation validation;private final BookingExpiry expiry;private final Clock clock;
    public BookingService(BookingRepository bookings,TripRepository trips,RequestRepository requests,VehicleRepository vehicles,AccountRepository accounts,AccountAccess access,DomainWrites writes,BookingValidation validation,BookingExpiry expiry,Clock clock){this.bookings=bookings;this.trips=trips;this.requests=requests;this.vehicles=vehicles;this.accounts=accounts;this.access=access;this.writes=writes;this.validation=validation;this.expiry=expiry;this.clock=clock;}
    private DomainFailure missing(){return new DomainFailure("NOT_FOUND","Resource not found");}
    private Context context(User actor,long tripId,long requestId){
        var trip=trips.findById(tripId).orElseThrow(this::missing);var request=requests.findById(requestId).orElseThrow(this::missing);var vehicle=vehicles.findById(trip.vehicleId()).orElseThrow(this::missing);
        return new Context(actor,trip,request,vehicle,accounts.findById(vehicle.ownerId()).orElseThrow(this::missing),accounts.findById(request.shipperId()).orElseThrow(this::missing));
    }
    private Booking owned(long id,User actor){if(!bookings.visibleTo(id,actor.id()))throw missing();var b=bookings.findById(id).orElseThrow(this::missing);b.requireParty(actor.id());return b;}
    private void version(Booking b,Long version){if(version!=null)Checks.version(version,b.rowVersion());}
    private void basic(Context c,boolean pending){
        validation.basic(c.trip(),c.request(),c.vehicle(),c.carrier(),c.shipper(),pending);
        if(trips.scheduleBlocked(c.vehicle().id(),c.trip().plan().schedule(),c.trip().id(),Checks.now(clock)))throw new DomainFailure("VEHICLE_UNAVAILABLE","Vehicle schedule is unavailable");
    }
    private <T> WriteOutcome<T> expired(){return WriteOutcome.conflict("INVALID_STATE","Trip or request expired; refresh before continuing");}
    private WriteOutcome<Prepared> prepareSubmit(long requestId,long tripId,String token){
        var actor=access.require(Permission.SUBMIT_BOOKING);var request=requests.findById(requestId).orElseThrow(this::missing);request.requireOwner(actor.id());validation.verify(token,actor.id(),requestId,tripId);
        var c=context(actor,tripId,requestId);if(expiry.expire(tripId,requestId,Checks.now(clock)))return expired();
        basic(c,false);if(bookings.requestBusy(requestId) || bookings.tripConfirmed(tripId))throw new DomainFailure("BOOKING_CONFLICT","Trip or request already booked");return WriteOutcome.success(new Prepared(c,null));
    }
    public Booking submit(long requestId,long tripId,String token){
        var prepared=writes.execute(()->prepareSubmit(requestId,tripId,token)).orThrow();RouteMetrics metrics;
        try{metrics=validation.acquire(prepared.context().trip(),prepared.context().request());}
        catch(DomainFailure failure){return writes.<WriteOutcome<Booking>>execute(()->{var current=prepareSubmit(requestId,tripId,token);if(current.failure()!=null)return new WriteOutcome<>(null,current.failure());return WriteOutcome.conflict(failure.code(),failure.getMessage());}).orThrow();}
        return writes.<WriteOutcome<Booking>>execute(()->{
            var preparation=prepareSubmit(requestId,tripId,token);if(preparation.failure()!=null)return new WriteOutcome<>(null,preparation.failure());var c=preparation.value().context();
            var claims=validation.verify(token,c.actor().id(),requestId,tripId);var result=validation.evaluate(c.trip(),c.request(),metrics);
            if(!claims.matches(c.trip().contentRevision(),c.request().contentRevision(),c.vehicle().contentRevision(),result.amountThb(),metrics.detourKm()))return WriteOutcome.conflict("STALE_QUOTE","Quote changed; refresh before submitting");
            var quote=new FreightQuote(claims.amountThb(),claims.issuedAt(),claims.tripRevision(),claims.requestRevision(),claims.vehicleRevision(),c.trip().plan().price(),result.evidence());
            var input=new BookingInputSnapshot(c.carrier().id(),c.shipper().id(),c.vehicle().type(),c.trip().plan(),c.request().plan());var now=Checks.now(clock);var b=Booking.pending(tripId,requestId,quote,input,ActorRef.user(c.actor().id()),now);
            c.request().markPending(now);requests.save(c.request());return WriteOutcome.success(bookings.save(b));
        }).orThrow();
    }
    private boolean revisionsMatch(Booking b,Context c){var q=b.quote();return q.tripRevision()==c.trip().contentRevision() && q.requestRevision()==c.request().contentRevision() && q.vehicleRevision()==c.vehicle().contentRevision();}
    private <T> WriteOutcome<T> stale(Booking b,Context c){b.reject(ActorRef.system(),BookingReason.STALE_QUOTE,Checks.now(clock));bookings.save(b);c.request().reopenOrExpire(Checks.now(clock));requests.save(c.request());return WriteOutcome.conflict("STALE_QUOTE","Quote changed; booking rejected; refresh before resubmitting");}
    private WriteOutcome<Prepared> prepareAccept(long id,Long version){
        var actor=access.require(Permission.REVIEW_BOOKING);var b=owned(id,actor);b.requireCarrier(actor.id());version(b,version);b.requirePending();var c=context(actor,b.tripId(),b.requestId());
        if(expiry.expire(b.tripId(),b.requestId(),Checks.now(clock)))return expired();if(!revisionsMatch(b,c))return stale(b,c);basic(c,true);return WriteOutcome.success(new Prepared(c,b));
    }
    public Booking accept(long id,Long version){
        var prepared=writes.execute(()->prepareAccept(id,version)).orThrow();RouteMetrics metrics;
        try{metrics=validation.acquire(prepared.context().trip(),prepared.context().request());}
        catch(DomainFailure failure){return writes.<WriteOutcome<Booking>>execute(()->{var current=prepareAccept(id,version);if(current.failure()!=null)return new WriteOutcome<>(null,current.failure());return WriteOutcome.conflict(failure.code(),failure.getMessage());}).orThrow();}
        return writes.<WriteOutcome<Booking>>execute(()->{
            var p=prepareAccept(id,version);if(p.failure()!=null)return new WriteOutcome<>(null,p.failure());var c=p.value().context();var b=p.value().booking();
            var amount=new CostCalculator().estimate(c.trip().plan().price(),metrics);
            if(!b.quote().matches(c.trip().contentRevision(),c.request().contentRevision(),c.vehicle().contentRevision(),amount,metrics.detourKm()))return stale(b,c);
            var result=validation.evaluate(c.trip(),c.request(),metrics);var now=Checks.now(clock);if(bookings.tripConfirmed(b.tripId()))throw new DomainFailure("BOOKING_CONFLICT","Trip already booked");
            c.trip().reserve(b.input().request().cargo().capacity(),now);c.request().markBooked(now);trips.save(c.trip());requests.save(c.request());b.accept(result.evidence(),ActorRef.user(c.actor().id()),now);var accepted=bookings.save(b);
            for(var competitor:bookings.pendingForTrip(b.tripId())){competitor.reject(ActorRef.system(),BookingReason.TRIP_RESERVED,now);bookings.save(competitor);var request=requests.findById(competitor.requestId()).orElseThrow(this::missing);request.reopenOrExpire(now);requests.save(request);}return WriteOutcome.success(accepted);
        }).orThrow();
    }
    public Booking reject(long id,Long version){return writes.<WriteOutcome<Booking>>execute(()->{
        var actor=access.require(Permission.REVIEW_BOOKING);var b=owned(id,actor);b.requireCarrier(actor.id());version(b,version);b.requirePending();
        if(expiry.expire(b.tripId(),b.requestId(),Checks.now(clock)))return expired();var now=Checks.now(clock);b.reject(ActorRef.user(actor.id()),BookingReason.CARRIER_REJECTED,now);var request=requests.findById(b.requestId()).orElseThrow(this::missing);request.reopenOrExpire(now);requests.save(request);return WriteOutcome.success(bookings.save(b));
    }).orThrow();}
    private boolean ready(Context c){
        var t=c.trip().plan();if(!c.vehicle().active() || !c.carrier().isActive() || trips.scheduleBlocked(c.vehicle().id(),t.schedule(),c.trip().id(),Checks.now(clock)))return false;
        try{new TripPlan(t.route(),t.schedule(),t.advertised(),t.maxDetourKm(),t.price(),t.originalLoad(),c.vehicle().maximum());return true;}catch(DomainFailure failure){return false;}
    }
    private BookingReason cancellationReason(User actor, String reasonCode) {
        BookingReason actorDefault = actor.role() == Role.CARRIER
                ? BookingReason.CARRIER_CANCELLED : BookingReason.SHIPPER_CANCELLED;
        BookingReason reason;
        try {
            reason = reasonCode == null ? actorDefault : BookingReason.valueOf(reasonCode);
        } catch (IllegalArgumentException invalid) {
            throw DomainFailure.invalid("reasonCode", "Reason not allowed for this actor");
        }
        if (reason != actorDefault && reason != BookingReason.PLAN_CHANGED) {
            throw DomainFailure.invalid("reasonCode", "Reason not allowed for this actor");
        }
        return reason;
    }

    public Booking cancel(long id, Long version, String reasonCode) {
        return writes.<WriteOutcome<Booking>>execute(() -> {
            User actor = access.require(Permission.CANCEL_BOOKING);
            Booking booking = owned(id, actor);
            version(booking, version);
            // Authorization must precede expiry cleanup: a denied command writes nothing.
            booking.requireCancellationBy(actor.id());
            BookingReason reason = cancellationReason(actor, reasonCode);
            Instant now = Checks.now(clock);
            if (booking.status() == BookingStatus.PENDING
                    && expiry.expire(booking.tripId(), booking.requestId(), now)) {
                return expired();
            }

            Context current = context(actor, booking.tripId(), booking.requestId());
            boolean releaseReservation = booking.status() == BookingStatus.ACCEPTED;
            booking.cancel(ActorRef.user(actor.id()), reason, now);
            if (releaseReservation) {
                current.trip().release(booking.input().request().cargo().capacity(), now, ready(current));
                trips.save(current.trip());
            }
            current.request().reopenOrExpire(now);
            requests.save(current.request());
            return WriteOutcome.success(bookings.save(booking));
        }).orThrow();
    }

    public Booking get(long id){return owned(id,access.require(Permission.TRACK_SHIPMENT));}
    public PageSlice<Booking> list(int page,int size,BookingStatus status){return bookings.findOwned(access.require(Permission.TRACK_SHIPMENT).id(),page,size,status);}
    public User viewer(){return access.require(Permission.TRACK_SHIPMENT);}
    public List<BookingStatusEvent> history(long id){get(id);return bookings.history(id);}
}
