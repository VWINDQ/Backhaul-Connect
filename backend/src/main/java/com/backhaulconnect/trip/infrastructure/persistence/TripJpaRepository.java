package com.backhaulconnect.trip.infrastructure.persistence;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import java.time.Instant;
import java.util.List;
interface TripJpaRepository extends JpaRepository<TripJpaEntity,Long> {
    List<TripJpaEntity> findByVehicleIdOrderByIdAsc(long vehicleId);
    String FILTER=" FROM backhaul_trips t JOIN vehicles v ON v.id=t.vehicle_id WHERE v.owner_id=:owner AND (:status IS NULL OR (:status='OPEN' AND t.status='OPEN' AND t.departure_at>:now) OR (:status='EXPIRED' AND (t.status='EXPIRED' OR (t.status='OPEN' AND t.departure_at<=:now))) OR (:status NOT IN ('OPEN','EXPIRED') AND t.status=:status))";
    @Query(value="SELECT t.*"+FILTER+" ORDER BY t.created_at DESC,t.id DESC",countQuery="SELECT COUNT(*)"+FILTER,nativeQuery=true)
    Page<TripJpaEntity> owned(@Param("owner") long owner,@Param("status") String status,@Param("now") Instant now,Pageable page);
    @Query(value="SELECT COUNT(*) FROM bookings WHERE trip_id=:id AND status IN ('PENDING','ACCEPTED','PICKED_UP','IN_TRANSIT')",nativeQuery=true)
    long outstanding(@Param("id") long id);
    @Query(value="SELECT COUNT(*) FROM backhaul_trips WHERE vehicle_id=:vehicle AND (:excluded IS NULL OR id<>:excluded) AND ((status IN ('OPEN','RESERVED','IN_PROGRESS','COMPLETED') AND departure_at<:until AND latest_arrival_at>:start AND (status<>'OPEN' OR departure_at>:now)) OR (status IN ('RESERVED','IN_PROGRESS') AND latest_arrival_at<=:now))",nativeQuery=true)
    long blocked(@Param("vehicle") long vehicle,@Param("start") Instant start,@Param("until") Instant until,@Param("excluded") Long excluded,@Param("now") Instant now);
    @Query(value="SELECT * FROM backhaul_trips WHERE status='OPEN' AND departure_at<=:now ORDER BY id LIMIT :limit",nativeQuery=true)
    List<TripJpaEntity> due(@Param("now") Instant now,@Param("limit") int limit);
}
