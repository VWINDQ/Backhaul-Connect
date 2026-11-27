package com.backhaulconnect.booking.infrastructure.persistence;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
interface BookingJpaRepository extends JpaRepository<BookingJpaEntity,Long> {
    boolean existsByRequestIdAndStatusIn(long requestId,List<String> statuses);
    boolean existsByTripIdAndStatusIn(long tripId,List<String> statuses);
    List<BookingJpaEntity> findByTripIdAndStatusOrderByIdAsc(long tripId,String status);
    List<BookingJpaEntity> findByRequestIdAndStatusOrderByIdAsc(long requestId,String status);
    String OWNED=" FROM bookings b JOIN backhaul_trips t ON t.id=b.trip_id JOIN vehicles v ON v.id=t.vehicle_id JOIN shipment_requests r ON r.id=b.request_id WHERE (v.owner_id=:actor OR r.shipper_id=:actor) AND (:status IS NULL OR b.status=:status)";
    @Query(value="SELECT COUNT(*) FROM bookings b JOIN backhaul_trips t ON t.id=b.trip_id JOIN vehicles v ON v.id=t.vehicle_id JOIN shipment_requests r ON r.id=b.request_id WHERE b.id=:id AND (v.owner_id=:actor OR r.shipper_id=:actor)",nativeQuery=true)
    long visible(@Param("id")long id,@Param("actor")long actor);
    @Query(value="SELECT b.*"+OWNED+" ORDER BY b.created_at DESC,b.id DESC",countQuery="SELECT COUNT(*)"+OWNED,nativeQuery=true)
    Page<BookingJpaEntity> owned(@Param("actor")long actor,@Param("status")String status,Pageable page);
}
