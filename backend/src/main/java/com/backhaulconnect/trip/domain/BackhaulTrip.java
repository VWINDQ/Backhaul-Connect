package com.backhaulconnect.trip.domain;
import com.backhaulconnect.shared.domain.*;
import java.time.Instant;

public final class BackhaulTrip {
    private final Long id;
    private final long vehicleId,rowVersion;
    private TripPlan plan;
    private Capacity remaining;
    private TripStatus status;
    private long contentRevision;
    public BackhaulTrip(Long id,long vehicleId,TripPlan plan,Capacity remaining,TripStatus status,long version,long revision) {
        if((id!=null && id<=0) || vehicleId<=0 || version<0 || revision<0) throw new IllegalArgumentException("Invalid trip identity/version");
        if(plan==null || remaining==null || status==null || !plan.advertised().contains(remaining)) throw DomainFailure.invalid("remainingCapacity","Invalid trip capacity/state");
        this.id=id;this.vehicleId=vehicleId;this.plan=plan;this.remaining=remaining;this.status=status;this.rowVersion=version;this.contentRevision=revision;
    }
    public TripStatus effectiveStatus(Instant now) {return status==TripStatus.OPEN && !now.isBefore(plan.schedule().start())?TripStatus.EXPIRED:status;}
    public boolean isOpenAt(Instant now) {return effectiveStatus(now)==TripStatus.OPEN;}
    private void requireOpen(Instant now) {if(!isOpenAt(now)) throw new DomainFailure("INVALID_STATE","Trip is not open");}
    public void edit(TripPlan replacement,Instant now) {requireOpen(now);if(!replacement.schedule().start().isAfter(now)) throw DomainFailure.invalid("departureAt","Departure must be in the future");if(!plan.equals(replacement))contentRevision++;plan=replacement;remaining=replacement.advertised();}
    public void cancel(Instant now) {requireOpen(now);status=TripStatus.CANCELLED;}
    public void expire(Instant now) {if(status!=TripStatus.OPEN || now.isBefore(plan.schedule().start())) throw new DomainFailure("INVALID_STATE","Trip is not due for expiry");status=TripStatus.EXPIRED;}
    public void reserve(Capacity cargo,Instant now) {requireOpen(now);cargo.requirePositive();remaining=remaining.minus(cargo);status=TripStatus.RESERVED;}
    public void release(Capacity cargo,Instant now,boolean ready) {
        if(status!=TripStatus.RESERVED) throw new DomainFailure("INVALID_STATE","Trip has no releasable reservation");
        Capacity released=remaining.plus(cargo);
        if(!released.equals(plan.advertised())) throw new DomainFailure("INVALID_STATE","Reservation snapshot does not restore advertised capacity");
        remaining=released;status=now.isBefore(plan.schedule().start())?(ready?TripStatus.OPEN:TripStatus.CANCELLED):TripStatus.EXPIRED;
    }
    public void start() {if(status!=TripStatus.RESERVED) throw new DomainFailure("INVALID_STATE","Trip is not reserved");status=TripStatus.IN_PROGRESS;}
    public void complete() {if(status!=TripStatus.IN_PROGRESS) throw new DomainFailure("INVALID_STATE","Trip is not in progress");status=TripStatus.COMPLETED;}
    public Long id(){return id;} public long vehicleId(){return vehicleId;} public TripPlan plan(){return plan;} public Capacity remaining(){return remaining;}
    public TripStatus status(){return status;} public long rowVersion(){return rowVersion;} public long contentRevision(){return contentRevision;}
}
