package com.backhaulconnect.shipment.domain;
import com.backhaulconnect.shared.domain.*;
import java.time.Instant;

public final class ShipmentRequest {
    private final Long id;
    private final long shipperId,rowVersion;
    private ShipmentPlan plan;
    private RequestStatus status;
    private long contentRevision;
    public ShipmentRequest(Long id,long shipperId,ShipmentPlan plan,RequestStatus status,long version,long revision) {
        if((id!=null && id<=0) || shipperId<=0 || version<0 || revision<0 || plan==null || status==null) throw new IllegalArgumentException("Invalid request identity/state");
        this.id=id;this.shipperId=shipperId;this.plan=plan;this.status=status;this.rowVersion=version;this.contentRevision=revision;
    }
    public void requireOwner(long actorId) {if(shipperId!=actorId) throw new DomainFailure("NOT_FOUND","Resource not found");}
    public RequestStatus effectiveStatus(Instant now) {return (status==RequestStatus.OPEN || status==RequestStatus.PENDING_BOOKING) && plan.window().expired(now)?RequestStatus.EXPIRED:status;}
    public boolean isOpenAt(Instant now) {return effectiveStatus(now)==RequestStatus.OPEN;}
    private void require(RequestStatus expected) {if(status!=expected) throw new DomainFailure("INVALID_STATE","Invalid request transition");}
    public void edit(ShipmentPlan replacement,Instant now) {
        if(!isOpenAt(now)) throw new DomainFailure("INVALID_STATE","Request is not open");
        if(replacement.window().expired(now)) throw DomainFailure.invalid("latestPickupAt","Pickup window has passed");
        if(!plan.equals(replacement))contentRevision++;plan=replacement;
    }
    public void cancel(Instant now) {if(!isOpenAt(now)) throw new DomainFailure("INVALID_STATE","Request is not open");status=RequestStatus.CANCELLED;}
    public void markPending(Instant now) {if(!isOpenAt(now)) throw new DomainFailure("INVALID_STATE","Request is not open");status=RequestStatus.PENDING_BOOKING;}
    public void markBooked(Instant now) {require(RequestStatus.PENDING_BOOKING);if(plan.window().expired(now)) throw new DomainFailure("INVALID_STATE","Pickup window has passed");status=RequestStatus.BOOKED;}
    public void markInTransit() {require(RequestStatus.BOOKED);status=RequestStatus.IN_TRANSIT;}
    public void complete() {require(RequestStatus.IN_TRANSIT);status=RequestStatus.COMPLETED;}
    public void reopenOrExpire(Instant now) {
        if(status!=RequestStatus.PENDING_BOOKING && status!=RequestStatus.BOOKED) throw new DomainFailure("INVALID_STATE","Request cannot reopen");
        status=plan.window().expired(now)?RequestStatus.EXPIRED:RequestStatus.OPEN;
    }
    public void expire(Instant now) {
        if((status!=RequestStatus.OPEN && status!=RequestStatus.PENDING_BOOKING) || !plan.window().expired(now)) throw new DomainFailure("INVALID_STATE","Request not due for expiry");
        status=RequestStatus.EXPIRED;
    }
    public Long id(){return id;} public long shipperId(){return shipperId;} public ShipmentPlan plan(){return plan;} public RequestStatus status(){return status;}
    public long rowVersion(){return rowVersion;} public long contentRevision(){return contentRevision;}
}
