package com.backhaulconnect.vehicle.infrastructure.persistence;
import com.backhaulconnect.vehicle.domain.*;
import com.backhaulconnect.shared.domain.*;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
@Repository
public class JpaVehicleRepository implements VehicleRepository {
    private final VehicleJpaRepository repository;private final Clock clock;
    public JpaVehicleRepository(VehicleJpaRepository repository,Clock clock){this.repository=repository;this.clock=clock;}
    public List<Vehicle> findByIds(Collection<Long> ids){return repository.withCategories(ids).stream().map(this::domain).toList();}
    public Optional<Vehicle> findById(long id){return repository.findById(id).map(this::domain);}
    public PageSlice<Vehicle> findOwned(long owner,int page,int size){var result=repository.findByOwnerId(owner,PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"createdAt","id")));return new PageSlice<>(result.getContent().stream().map(this::domain).toList(),page,size,result.getTotalElements());}
    public boolean ownerHasPlate(long owner,String plate,Long excluded){return repository.ownerHasPlate(owner,plate,excluded)>0;}
    public boolean hasOpenWork(long id,Instant now){return repository.hasOpenWork(id,now)>0;}
    public Vehicle save(Vehicle vehicle){
        var e=vehicle.id()==null?new VehicleJpaEntity():repository.findById(vehicle.id()).orElseThrow(()->new DomainFailure("NOT_FOUND","Resource not found"));
        if(e.id!=null)Checks.version(vehicle.rowVersion(),e.rowVersion);var now=Checks.now(clock);if(e.id==null)e.createdAt=now;
        e.ownerId=vehicle.ownerId();e.licensePlate=vehicle.licensePlate();e.vehicleType=vehicle.type().name();e.maxWeightKg=vehicle.maximum().weightKg();e.maxVolumeM3=vehicle.maximum().volumeM3();e.active=vehicle.active();e.contentRevision=vehicle.contentRevision();e.updatedAt=now;
        e.categories.clear();e.categories.addAll(vehicle.supported().stream().map(Enum::name).toList());return domain(repository.saveAndFlush(e));
    }
    private Vehicle domain(VehicleJpaEntity e){return new Vehicle(e.id,e.ownerId,e.licensePlate,VehicleType.valueOf(e.vehicleType),new Capacity(e.maxWeightKg,e.maxVolumeM3),e.categories.stream().map(CargoCategory::valueOf).collect(Collectors.toSet()),e.active,e.rowVersion,e.contentRevision);}
}
