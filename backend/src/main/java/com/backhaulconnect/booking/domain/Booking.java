package com.backhaulconnect.booking.domain;
import com.backhaulconnect.booking.domain.validation.RouteEvidence;
import com.backhaulconnect.shared.domain.*;
import java.time.Instant;
import java.util.*;
public final class Booking {
    private final Long id;private final long tripId,requestId,rowVersion;private final FreightQuote quote;private final BookingInputSnapshot input;private final Instant createdAt;
    private BookingStatus status;private Instant updatedAt,acceptedAt,deliveredAt;private RouteEvidence acceptedEvidence;
    private final List<BookingStatusEvent> events=new ArrayList<>();
    public Booking(Long id,long tripId,long requestId,long rowVersion,FreightQuote quote,BookingInputSnapshot input,BookingStatus status,Instant createdAt,Instant updatedAt,Instant acceptedAt,Instant deliveredAt,RouteEvidence acceptedEvidence){
        if((id!=null && id<=0) || tripId<=0 || requestId<=0 || rowVersion<0 || quote==null || input==null || status==null || createdAt==null || updatedAt==null || updatedAt.isBefore(createdAt) || (deliveredAt!=null && (acceptedAt==null || deliveredAt.isBefore(acceptedAt))))throw new IllegalArgumentException("Invalid booking persistence state");
        if(createdAt.isBefore(quote.quotedAt()) || ((status.operational() || status==BookingStatus.DELIVERED) && acceptedAt==null)
            || ((acceptedAt==null)!=(acceptedEvidence==null)) || ((status==BookingStatus.DELIVERED)!=(deliveredAt!=null)))throw new IllegalArgumentException("Inconsistent booking timestamps/evidence");
        this.id=id;this.tripId=tripId;this.requestId=requestId;this.rowVersion=rowVersion;this.quote=quote;this.input=input;this.status=status;this.createdAt=createdAt;this.updatedAt=updatedAt;this.acceptedAt=acceptedAt;this.deliveredAt=deliveredAt;this.acceptedEvidence=acceptedEvidence;
    }
    public static Booking pending(long trip,long request,FreightQuote quote,BookingInputSnapshot input,ActorRef actor,Instant now){var booking=new Booking(null,trip,request,0,quote,input,BookingStatus.PENDING,now,now,null,null,null);booking.events.add(new BookingStatusEvent(null,null,BookingStatus.PENDING,actor,now,null));return booking;}
    public void requireParty(long actor){if(input.carrierId()!=actor && input.shipperId()!=actor)throw new DomainFailure("NOT_FOUND","Resource not found");}
    public void requireCarrier(long actor){if(input.carrierId()!=actor)throw new DomainFailure("NOT_FOUND","Resource not found");}
    public void requireCancellationBy(long actor) {
        requireParty(actor);
        if (status == BookingStatus.PENDING && input.shipperId() != actor) {
            throw new DomainFailure("FORBIDDEN", "Only the owning Shipper may cancel a pending booking");
        }
    }
    public void requirePending(){if(status!=BookingStatus.PENDING)throw new DomainFailure("BOOKING_CONFLICT","Booking is not pending");}
    private void transition(BookingStatus next,ActorRef actor,BookingReason reason,Instant now){
        if(now.isBefore(updatedAt))throw new IllegalStateException("Audit clock moved backwards");
        events.add(new BookingStatusEvent(null,status,next,actor,now,reason));status=next;updatedAt=now;
    }
    public void accept(RouteEvidence evidence,ActorRef actor,Instant now){requirePending();if(evidence==null)throw new IllegalArgumentException("Accepted evidence required");transition(BookingStatus.ACCEPTED,actor,null,now);acceptedAt=now;acceptedEvidence=evidence;}
    public void reject(ActorRef actor,BookingReason reason,Instant now){requirePending();if(reason==null || (reason!=BookingReason.CARRIER_REJECTED && !reason.systemOnly()))throw DomainFailure.invalid("reasonCode","Invalid rejection reason");transition(BookingStatus.REJECTED,actor,reason,now);}
    public void cancel(ActorRef actor,BookingReason reason,Instant now) {
        if (actor.kind() != ActorRef.Kind.USER) {
            throw new DomainFailure("FORBIDDEN", "Cancellation requires an authorized user");
        }
        requireCancellationBy(actor.userId());
        if (status != BookingStatus.PENDING && status != BookingStatus.ACCEPTED) {
            throw new DomainFailure("INVALID_STATE", "Booking cannot be cancelled");
        }
        if (reason == null || reason.systemOnly() || reason == BookingReason.CARRIER_REJECTED) {
            throw DomainFailure.invalid("reasonCode", "Invalid cancellation reason");
        }
        transition(BookingStatus.CANCELLED,actor,reason,now);
    }
    public void pickup(ActorRef actor,Instant now){if(status!=BookingStatus.ACCEPTED)throw new DomainFailure("INVALID_STATE","Booking is not accepted");transition(BookingStatus.PICKED_UP,actor,null,now);}
    public void startDelivery(ActorRef actor,Instant now){if(status!=BookingStatus.PICKED_UP)throw new DomainFailure("INVALID_STATE","Booking is not picked up");transition(BookingStatus.IN_TRANSIT,actor,null,now);}
    public void deliver(ActorRef actor,Instant now){if(status!=BookingStatus.IN_TRANSIT)throw new DomainFailure("INVALID_STATE","Booking is not in transit");transition(BookingStatus.DELIVERED,actor,null,now);deliveredAt=now;}
    public Long id(){return id;}public long tripId(){return tripId;}public long requestId(){return requestId;}public long rowVersion(){return rowVersion;}public FreightQuote quote(){return quote;}public BookingInputSnapshot input(){return input;}public BookingStatus status(){return status;}public Instant createdAt(){return createdAt;}public Instant updatedAt(){return updatedAt;}public Instant acceptedAt(){return acceptedAt;}public Instant deliveredAt(){return deliveredAt;}public RouteEvidence acceptedEvidence(){return acceptedEvidence;}public List<BookingStatusEvent> newEvents(){return List.copyOf(events);}
}
