package com.backhaulconnect.shipment.application;
import com.backhaulconnect.account.application.AccountAccess;
import com.backhaulconnect.account.domain.Permission;
import com.backhaulconnect.shared.application.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shipment.domain.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.*;

@Service
public final class RequestService {
    public record Changes(Cargo cargo,Location pickup,Location dropoff,Instant earliestPickup,Instant latestPickup,Instant deadline,BigDecimal budget,BigDecimal maxDetour) {}
    private final RequestRepository requests;private final AccountAccess access;private final DomainWrites writes;private final Clock clock;private final StatusAudit audit;private final ResourceExpiry expiry;
    public RequestService(RequestRepository requests,AccountAccess access,DomainWrites writes,Clock clock,StatusAudit audit,ResourceExpiry expiry){this.requests=requests;this.access=access;this.writes=writes;this.clock=clock;this.audit=audit;this.expiry=expiry;}
    private ShipmentRequest owned(long id,long owner){var request=requests.findById(id).orElseThrow(()->new DomainFailure("NOT_FOUND","Resource not found"));request.requireOwner(owner);return request;}
    public ShipmentRequest create(ShipmentPlan plan){return writes.execute(()->{
        var actor=access.require(Permission.MANAGE_REQUESTS);var now=Checks.now(clock);if(plan.window().expired(now))throw DomainFailure.invalid("latestPickupAt","Pickup window has passed");
        var saved=requests.save(new ShipmentRequest(null,actor.id(),plan,RequestStatus.OPEN,0,0));audit.changed("REQUEST",saved.id(),null,"OPEN",actor.id(),null,now);return saved;
    });}
    public ShipmentRequest get(long id){return owned(id,access.require(Permission.MANAGE_REQUESTS).id());}
    public PageSlice<ShipmentRequest> list(int page,int size,RequestStatus status){return requests.findOwned(access.require(Permission.MANAGE_REQUESTS).id(),page,size,status,Checks.now(clock));}
    public ShipmentRequest edit(long id,long version,Changes change){return writes.<WriteOutcome<ShipmentRequest>>execute(()->{
        var actor=access.require(Permission.MANAGE_REQUESTS);var request=owned(id,actor.id());Checks.version(version,request.rowVersion());
        var old=request.plan();var plan=new ShipmentPlan(change.cargo()==null?old.cargo():change.cargo(),change.pickup()==null?old.pickup():change.pickup(),change.dropoff()==null?old.dropoff():change.dropoff(),
            new PickupWindow(change.earliestPickup()==null?old.window().earliestPickupAt():change.earliestPickup(),change.latestPickup()==null?old.window().latestPickupAt():change.latestPickup(),change.deadline()==null?old.window().deliveryDeadlineAt():change.deadline()),
            change.budget()==null?old.budgetThb():change.budget(),change.maxDetour()==null?old.maxDetourKm():change.maxDetour());
        if(expiry.expireRequest(id,Checks.now(clock)))return WriteOutcome.conflict("INVALID_STATE","Request expired; refresh before continuing");
        if(requests.hasOutstandingBooking(id))throw new DomainFailure("INVALID_STATE","Resolve pending/active booking before editing request");
        request.edit(plan,Checks.now(clock));return WriteOutcome.success(requests.save(request));
    }).orThrow();}
    public ShipmentRequest cancel(long id,Long version,String reason){return writes.<WriteOutcome<ShipmentRequest>>execute(()->{
        var actor=access.require(Permission.MANAGE_REQUESTS);var request=owned(id,actor.id());if(version!=null)Checks.version(version,request.rowVersion());
        if(expiry.expireRequest(id,Checks.now(clock)))return WriteOutcome.conflict("INVALID_STATE","Request expired; refresh before continuing");
        if(requests.hasOutstandingBooking(id))throw new DomainFailure("INVALID_STATE","Resolve pending/active booking before cancelling request");
        var before=request.status();var now=Checks.now(clock);request.cancel(now);var saved=requests.save(request);audit.changed("REQUEST",id,before.name(),saved.status().name(),actor.id(),reason,now);return WriteOutcome.success(saved);
    }).orThrow();}
}
