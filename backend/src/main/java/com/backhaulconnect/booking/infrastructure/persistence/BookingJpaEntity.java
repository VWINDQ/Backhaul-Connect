package com.backhaulconnect.booking.infrastructure.persistence;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.Instant;
@Entity @Table(name="bookings")
class BookingJpaEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(name="trip_id",nullable=false) long tripId;
    @Column(name="request_id",nullable=false) long requestId;
    @Column(nullable=false,length=20) String status;
    @Column(name="quoted_amount_thb",nullable=false,precision=14,scale=2) BigDecimal quotedAmountThb;
    @Column(name="quoted_at",nullable=false) Instant quotedAt;
    @Column(name="base_price_snapshot_thb",nullable=false,precision=14,scale=2) BigDecimal basePrice;
    @Column(name="detour_rate_snapshot_thb_per_km",nullable=false,precision=12,scale=2) BigDecimal rate;
    @Column(name="trip_content_revision",nullable=false) long tripRevision;
    @Column(name="request_content_revision",nullable=false) long requestRevision;
    @Column(name="vehicle_content_revision",nullable=false) long vehicleRevision;
    @Column(name="cargo_weight_snapshot_kg",nullable=false,precision=12,scale=3) BigDecimal weight;
    @Column(name="cargo_volume_snapshot_m3",nullable=false,precision=12,scale=3) BigDecimal volume;
    @Column(name="original_distance_km",nullable=false,precision=12,scale=3) BigDecimal originalDistance;
    @Column(name="new_distance_km",nullable=false,precision=12,scale=3) BigDecimal newDistance;
    @Column(name="detour_km",nullable=false,precision=12,scale=3) BigDecimal detour;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name="route_metrics_json",nullable=false,columnDefinition="json") String evidence;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name="accepted_route_metrics_json",columnDefinition="json") String acceptedEvidence;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name="booking_input_snapshot_json",columnDefinition="json") String input;
    @Column(name="accepted_at") Instant acceptedAt;
    @Column(name="delivered_at") Instant deliveredAt;
    @Version @Column(name="row_version",nullable=false) long rowVersion;
    @Column(name="created_at",nullable=false) Instant createdAt;
    @Column(name="updated_at",nullable=false) Instant updatedAt;
}
