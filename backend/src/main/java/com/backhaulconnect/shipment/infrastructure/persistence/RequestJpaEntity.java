package com.backhaulconnect.shipment.infrastructure.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name="shipment_requests")
class RequestJpaEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Version @Column(name="row_version",nullable=false) Long rowVersion;
    @Column(name="content_revision",nullable=false) long contentRevision;
    @Column(name="created_at",nullable=false) Instant createdAt;
    @Column(name="updated_at",nullable=false) Instant updatedAt;
    @Column(name="shipper_id",nullable=false) long shipperId;
    @Column(name="cargo_name",length=120,nullable=false) String cargoName;
    @Column(name="cargo_category",length=20,nullable=false) String cargoCategory;
    @Column(name="cargo_weight_kg",precision=12,scale=3,nullable=false) BigDecimal cargoWeightKg;
    @Column(name="cargo_volume_m3",precision=12,scale=3,nullable=false) BigDecimal cargoVolumeM3;
    @Column(name="pickup_label",length=255,nullable=false) String pickupLabel;
    @Column(name="dropoff_label",length=255,nullable=false) String dropoffLabel;
    @Column(name="pickup_lat",precision=9,scale=6,nullable=false) BigDecimal pickupLat;
    @Column(name="pickup_lon",precision=9,scale=6,nullable=false) BigDecimal pickupLon;
    @Column(name="dropoff_lat",precision=9,scale=6,nullable=false) BigDecimal dropoffLat;
    @Column(name="dropoff_lon",precision=9,scale=6,nullable=false) BigDecimal dropoffLon;
    @Column(name="earliest_pickup_at",nullable=false) Instant earliestPickupAt;
    @Column(name="latest_pickup_at",nullable=false) Instant latestPickupAt;
    @Column(name="delivery_deadline_at",nullable=false) Instant deliveryDeadlineAt;
    @Column(name="budget_thb",precision=14,scale=2,nullable=false) BigDecimal budgetThb;
    @Column(name="max_detour_km",precision=12,scale=3,nullable=false) BigDecimal maxDetourKm;
    @Column(name="status",length=20,nullable=false) String status;
    protected RequestJpaEntity() {}
}
