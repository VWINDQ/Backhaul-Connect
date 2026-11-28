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
    @Query(value="SELECT COUNT(*) FROM backhaul_trips busy CROSS JOIN (SELECT :vehicle AS vehicle_id, :start AS departure_at, :until AS latest_arrival_at, CAST(:excluded AS SIGNED) AS id) candidate WHERE " + TripScheduleSql.BLOCKS_OTHER,nativeQuery=true)
    long blocked(@Param("vehicle") long vehicle,@Param("start") Instant start,@Param("until") Instant until,@Param("excluded") Long excluded,@Param("now") Instant now);
    String AVAILABLE = """
        FROM backhaul_trips candidate
        JOIN vehicles vehicle ON vehicle.id = candidate.vehicle_id
        JOIN users carrier ON carrier.id = vehicle.owner_id
        WHERE candidate.status = 'OPEN' AND candidate.departure_at > :now
          AND vehicle.active = TRUE AND carrier.status = 'ACTIVE' AND carrier.role = 'CARRIER'
          AND NOT EXISTS (SELECT 1 FROM bookings booking
                          WHERE booking.trip_id = candidate.id
                          AND booking.status IN ('ACCEPTED','PICKED_UP','IN_TRANSIT'))
          AND NOT EXISTS (SELECT 1 FROM backhaul_trips busy WHERE
        """ + TripScheduleSql.BLOCKS_OTHER + ")";
    @Query(value="SELECT COUNT(*) " + AVAILABLE,nativeQuery=true)
    long availableCount(@Param("now") Instant now);
    @Query(value="SELECT candidate.* " + AVAILABLE + """
          AND candidate.remaining_weight_kg >= :weight AND candidate.remaining_volume_m3 >= :volume
          AND EXISTS (SELECT 1 FROM vehicle_cargo_categories cargo
                      WHERE cargo.vehicle_id = candidate.vehicle_id AND cargo.category = :category)
        ORDER BY candidate.id
        """,nativeQuery=true)
    List<TripJpaEntity> available(@Param("now") Instant now,@Param("weight")java.math.BigDecimal weight,
                                @Param("volume")java.math.BigDecimal volume,@Param("category")String category);
    @Query(value="SELECT candidate.* " + AVAILABLE + """
          AND candidate.id = :tripId
          AND candidate.remaining_weight_kg >= :weight AND candidate.remaining_volume_m3 >= :volume
          AND EXISTS (SELECT 1 FROM vehicle_cargo_categories cargo
                      WHERE cargo.vehicle_id = candidate.vehicle_id AND cargo.category = :category)
        """,nativeQuery=true)
    List<TripJpaEntity> availableOne(@Param("tripId")long tripId,@Param("now")Instant now,
                                   @Param("weight")java.math.BigDecimal weight,@Param("volume")java.math.BigDecimal volume,
                                   @Param("category")String category);
    @Query(value="SELECT * FROM backhaul_trips WHERE status='OPEN' AND departure_at<=:now ORDER BY id LIMIT :limit",nativeQuery=true)
    List<TripJpaEntity> due(@Param("now") Instant now,@Param("limit") int limit);
}
