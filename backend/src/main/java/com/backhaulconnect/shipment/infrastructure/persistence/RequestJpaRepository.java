package com.backhaulconnect.shipment.infrastructure.persistence;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
import java.time.Instant;
import java.util.List;
interface RequestJpaRepository extends JpaRepository<RequestJpaEntity,Long> {
    String FILTER=" FROM shipment_requests r WHERE r.shipper_id=:owner AND (:status IS NULL OR (:status IN ('OPEN','PENDING_BOOKING') AND r.status=:status AND r.latest_pickup_at>=:now) OR (:status='EXPIRED' AND (r.status='EXPIRED' OR (r.status IN ('OPEN','PENDING_BOOKING') AND r.latest_pickup_at<:now))) OR (:status NOT IN ('OPEN','PENDING_BOOKING','EXPIRED') AND r.status=:status))";
    @Query(value="SELECT r.*"+FILTER+" ORDER BY r.created_at DESC,r.id DESC",countQuery="SELECT COUNT(*)"+FILTER,nativeQuery=true)
    Page<RequestJpaEntity> owned(@Param("owner") long owner,@Param("status") String status,@Param("now") Instant now,Pageable page);
    @Query(value="SELECT COUNT(*) FROM bookings WHERE request_id=:id AND status IN ('PENDING','ACCEPTED','PICKED_UP','IN_TRANSIT')",nativeQuery=true)
    long outstanding(@Param("id") long id);
    @Query(value="SELECT * FROM shipment_requests WHERE status IN ('OPEN','PENDING_BOOKING') AND latest_pickup_at<:now ORDER BY id LIMIT :limit",nativeQuery=true)
    List<RequestJpaEntity> due(@Param("now") Instant now,@Param("limit") int limit);
}
