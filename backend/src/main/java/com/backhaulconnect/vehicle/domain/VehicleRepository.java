package com.backhaulconnect.vehicle.domain;
import com.backhaulconnect.shared.domain.PageSlice;
import java.time.Instant;
import java.util.Optional;
public interface VehicleRepository {
    Optional<Vehicle> findById(long id);
    java.util.List<Vehicle> findByIds(java.util.Collection<Long> ids);
    Vehicle save(Vehicle vehicle);
    PageSlice<Vehicle> findOwned(long ownerId,int page,int size);
    boolean ownerHasPlate(long ownerId,String plate,Long excludingId);
    boolean hasOpenWork(long vehicleId,Instant now);
}
