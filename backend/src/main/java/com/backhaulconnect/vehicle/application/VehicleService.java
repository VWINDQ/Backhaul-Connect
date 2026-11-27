package com.backhaulconnect.vehicle.application;
import com.backhaulconnect.account.application.AccountAccess;
import com.backhaulconnect.account.domain.Permission;
import com.backhaulconnect.shared.application.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.vehicle.domain.*;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.util.Set;

@Service
public final class VehicleService {
    public record Changes(String licensePlate,VehicleType type,Capacity maximum,Set<CargoCategory> supported) {}
    private final VehicleRepository vehicles;private final AccountAccess access;private final DomainWrites writes;private final Clock clock;private final StatusAudit audit;private final ResourceExpiry expiry;
    public VehicleService(VehicleRepository vehicles,AccountAccess access,DomainWrites writes,Clock clock,StatusAudit audit,ResourceExpiry expiry) {this.vehicles=vehicles;this.access=access;this.writes=writes;this.clock=clock;this.audit=audit;this.expiry=expiry;}
    private Vehicle owned(long id,long actor) {var vehicle=vehicles.findById(id).orElseThrow(()->new DomainFailure("NOT_FOUND","Resource not found"));vehicle.requireOwner(actor);return vehicle;}
    public Vehicle create(String plate,VehicleType type,Capacity maximum,Set<CargoCategory> supported) {
        return writes.execute(()->{
            var actor=access.require(Permission.MANAGE_VEHICLES);var candidate=new Vehicle(null,actor.id(),plate,type,maximum,supported,true,0,0);
            unique(candidate);var saved=vehicles.save(candidate);audit.changed("VEHICLE",saved.id(),null,"ACTIVE",actor.id(),null,Checks.now(clock));return saved;
        });
    }
    private void unique(Vehicle vehicle) {if(vehicles.ownerHasPlate(vehicle.ownerId(),vehicle.licensePlate(),vehicle.id())) throw new DomainFailure("INVALID_STATE","License plate already registered for this owner");}
    public Vehicle get(long id) {return owned(id,access.require(Permission.MANAGE_VEHICLES).id());}
    public PageSlice<Vehicle> list(int page,int size) {return vehicles.findOwned(access.require(Permission.MANAGE_VEHICLES).id(),page,size);}
    public Vehicle edit(long id,long version,Changes change) {
        return writes.<WriteOutcome<Vehicle>>execute(()->{
            var actor=access.require(Permission.MANAGE_VEHICLES);var vehicle=owned(id,actor.id());Checks.version(version,vehicle.rowVersion());
            var candidate=new Vehicle(vehicle.id(),vehicle.ownerId(),change.licensePlate()==null?vehicle.licensePlate():change.licensePlate(),change.type()==null?vehicle.type():change.type(),change.maximum()==null?vehicle.maximum():change.maximum(),change.supported()==null?vehicle.supported():change.supported(),vehicle.active(),vehicle.rowVersion(),vehicle.contentRevision());unique(candidate);
            if(expiry.expireVehicleWork(id,Checks.now(clock)))return WriteOutcome.conflict("INVALID_STATE","Expired work cleaned up; retry command");
            if(vehicles.hasOpenWork(id,Checks.now(clock))) throw new DomainFailure("VEHICLE_UNAVAILABLE","Resolve active trips/bookings before editing vehicle");
            vehicle.edit(change.licensePlate()==null?vehicle.licensePlate():change.licensePlate(),change.type()==null?vehicle.type():change.type(),change.maximum()==null?vehicle.maximum():change.maximum(),change.supported()==null?vehicle.supported():change.supported());
            unique(vehicle);return WriteOutcome.success(vehicles.save(vehicle));
        }).orThrow();
    }
    public Vehicle deactivate(long id,Long version) {
        return writes.<WriteOutcome<Vehicle>>execute(()->{
            var actor=access.require(Permission.MANAGE_VEHICLES);var vehicle=owned(id,actor.id());if(version!=null)Checks.version(version,vehicle.rowVersion());
            if(expiry.expireVehicleWork(id,Checks.now(clock)))return WriteOutcome.conflict("INVALID_STATE","Expired work cleaned up; retry command");
            if(vehicles.hasOpenWork(id,Checks.now(clock))) throw new DomainFailure("VEHICLE_UNAVAILABLE","Resolve active trips/bookings before deactivation");
            vehicle.deactivate();var saved=vehicles.save(vehicle);audit.changed("VEHICLE",id,"ACTIVE","INACTIVE",actor.id(),null,Checks.now(clock));return WriteOutcome.success(saved);
        }).orThrow();
    }
}
