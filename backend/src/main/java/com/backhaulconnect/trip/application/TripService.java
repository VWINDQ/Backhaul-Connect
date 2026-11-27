package com.backhaulconnect.trip.application;
import com.backhaulconnect.account.application.AccountAccess;
import com.backhaulconnect.account.domain.Permission;
import com.backhaulconnect.shared.application.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.vehicle.domain.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.*;

@Service
public final class TripService {
    public record Draft(Route route,TimeRange schedule,Capacity advertised,BigDecimal maxDetourKm,PricePolicy price,OriginalLoad originalLoad) {}
    public record Changes(Location origin,Location destination,Instant departureAt,Instant latestArrivalAt,Capacity advertised,BigDecimal maxDetourKm,BigDecimal basePrice,BigDecimal detourRate,OriginalLoad originalLoad) {}
    private final TripRepository trips;private final VehicleRepository vehicles;private final AccountAccess access;private final DomainWrites writes;private final Clock clock;private final StatusAudit audit;private final ResourceExpiry expiry;
    public TripService(TripRepository trips,VehicleRepository vehicles,AccountAccess access,DomainWrites writes,Clock clock,StatusAudit audit,ResourceExpiry expiry){this.trips=trips;this.vehicles=vehicles;this.access=access;this.writes=writes;this.clock=clock;this.audit=audit;this.expiry=expiry;}
    private Vehicle vehicle(long id,long owner){var vehicle=vehicles.findById(id).orElseThrow(()->new DomainFailure("NOT_FOUND","Resource not found"));vehicle.requireOwner(owner);return vehicle;}
    private BackhaulTrip owned(long id,long owner){var trip=trips.findById(id).orElseThrow(()->new DomainFailure("NOT_FOUND","Resource not found"));vehicle(trip.vehicleId(),owner);return trip;}
    private void ready(Vehicle vehicle){if(!vehicle.active())throw new DomainFailure("VEHICLE_UNAVAILABLE","Vehicle is inactive");}
    private void schedule(long vehicleId,TimeRange range,Long excluded,Instant now){if(!range.start().isAfter(now))throw DomainFailure.invalid("departureAt","Departure must be in the future");if(trips.scheduleBlocked(vehicleId,range,excluded,now))throw new DomainFailure("TRIP_OVERLAP","Vehicle schedule is unavailable");}
    public BackhaulTrip create(long vehicleId,Draft draft){return writes.<WriteOutcome<BackhaulTrip>>execute(()->{
        var actor=access.require(Permission.MANAGE_TRIPS);var vehicle=vehicle(vehicleId,actor.id());ready(vehicle);var now=Checks.now(clock);
        var plan=new TripPlan(draft.route(),draft.schedule(),draft.advertised(),draft.maxDetourKm(),draft.price(),draft.originalLoad(),vehicle.maximum());
        if(!draft.schedule().start().isAfter(now))throw DomainFailure.invalid("departureAt","Departure must be in the future");
        if(expiry.expireVehicleWork(vehicleId,now))return WriteOutcome.conflict("INVALID_STATE","Expired work cleaned up; retry command");schedule(vehicleId,draft.schedule(),null,now);
        var saved=trips.save(new BackhaulTrip(null,vehicleId,plan,plan.advertised(),TripStatus.OPEN,0,0));audit.changed("TRIP",saved.id(),null,"OPEN",actor.id(),null,now);return WriteOutcome.success(saved);
    }).orThrow();}
    public BackhaulTrip get(long id){return owned(id,access.require(Permission.MANAGE_TRIPS).id());}
    public PageSlice<BackhaulTrip> list(int page,int size,TripStatus status){return trips.findOwned(access.require(Permission.MANAGE_TRIPS).id(),page,size,status,Checks.now(clock));}
    public BackhaulTrip edit(long id,long version,Changes change){return writes.<WriteOutcome<BackhaulTrip>>execute(()->{
        var actor=access.require(Permission.MANAGE_TRIPS);var trip=owned(id,actor.id());Checks.version(version,trip.rowVersion());
        var vehicle=vehicle(trip.vehicleId(),actor.id());var old=trip.plan();var now=Checks.now(clock);
        var range=new TimeRange(change.departureAt()==null?old.schedule().start():change.departureAt(),change.latestArrivalAt()==null?old.schedule().end():change.latestArrivalAt());
        var plan=new TripPlan(new Route(change.origin()==null?old.route().origin():change.origin(),change.destination()==null?old.route().destination():change.destination()),range,
            change.advertised()==null?old.advertised():change.advertised(),change.maxDetourKm()==null?old.maxDetourKm():change.maxDetourKm(),
            new PricePolicy(change.basePrice()==null?old.price().basePriceThb():change.basePrice(),change.detourRate()==null?old.price().detourRateThbPerKm():change.detourRate()),
            change.originalLoad()==null?old.originalLoad():change.originalLoad(),vehicle.maximum());
        if(expiry.expireTrip(id,now))return WriteOutcome.conflict("INVALID_STATE","Trip expired; refresh before continuing");
        if(trips.hasOutstandingBooking(id))throw new DomainFailure("INVALID_STATE","Resolve pending/active bookings before editing trip");
        ready(vehicle);schedule(trip.vehicleId(),range,id,now);
        trip.edit(plan,now);return WriteOutcome.success(trips.save(trip));
    }).orThrow();}
    public BackhaulTrip cancel(long id,Long version,String reason){return writes.<WriteOutcome<BackhaulTrip>>execute(()->{
        var actor=access.require(Permission.MANAGE_TRIPS);var trip=owned(id,actor.id());if(version!=null)Checks.version(version,trip.rowVersion());
        if(expiry.expireTrip(id,Checks.now(clock)))return WriteOutcome.conflict("INVALID_STATE","Trip expired; refresh before continuing");
        if(trips.hasOutstandingBooking(id))throw new DomainFailure("INVALID_STATE","Resolve pending/active bookings before cancelling trip");
        var before=trip.status();var now=Checks.now(clock);trip.cancel(now);var saved=trips.save(trip);audit.changed("TRIP",id,before.name(),saved.status().name(),actor.id(),reason,now);return WriteOutcome.success(saved);
    }).orThrow();}
}
