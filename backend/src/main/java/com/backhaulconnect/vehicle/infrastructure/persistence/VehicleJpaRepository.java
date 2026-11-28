package com.backhaulconnect.vehicle.infrastructure.persistence;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import java.time.Instant;
interface VehicleJpaRepository extends JpaRepository<VehicleJpaEntity,Long> {
    @EntityGraph(attributePaths="categories")
    @Query("select distinct vehicle from VehicleJpaEntity vehicle where vehicle.id in :ids")
    java.util.List<VehicleJpaEntity> withCategories(@Param("ids") java.util.Collection<Long> ids);
    Page<VehicleJpaEntity> findByOwnerId(long ownerId,Pageable page);
    @Query(value="SELECT COUNT(*) FROM vehicles WHERE owner_id=:owner AND license_plate=:plate AND (:excluded IS NULL OR id<>:excluded)",nativeQuery=true)
    long ownerHasPlate(@Param("owner") long owner,@Param("plate") String plate,@Param("excluded") Long excluded);
    @Query(value="SELECT COUNT(*) FROM backhaul_trips t WHERE t.vehicle_id=:vehicle AND (t.status IN ('RESERVED','IN_PROGRESS') OR (t.status='OPEN' AND t.departure_at>:now) OR EXISTS (SELECT 1 FROM bookings b WHERE b.trip_id=t.id AND b.status IN ('PENDING','ACCEPTED','PICKED_UP','IN_TRANSIT')))",nativeQuery=true)
    long hasOpenWork(@Param("vehicle") long vehicle,@Param("now") Instant now);
}
