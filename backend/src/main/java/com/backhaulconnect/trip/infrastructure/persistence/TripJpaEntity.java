package com.backhaulconnect.trip.infrastructure.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name="backhaul_trips")
class TripJpaEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Version @Column(name="row_version",nullable=false) Long rowVersion;
    @Column(name="content_revision",nullable=false) long contentRevision;
    @Column(name="created_at",nullable=false) Instant createdAt;
    @Column(name="updated_at",nullable=false) Instant updatedAt;
    @Column(name="vehicle_id",nullable=false) long vehicleId;
    @Column(name="origin_label",length=255,nullable=false) String originLabel;
    @Column(name="destination_label",length=255,nullable=false) String destinationLabel;
    @Column(name="origin_lat",precision=9,scale=6,nullable=false) BigDecimal originLat;
    @Column(name="origin_lon",precision=9,scale=6,nullable=false) BigDecimal originLon;
    @Column(name="destination_lat",precision=9,scale=6,nullable=false) BigDecimal destinationLat;
    @Column(name="destination_lon",precision=9,scale=6,nullable=false) BigDecimal destinationLon;
    @Column(name="departure_at",nullable=false) Instant departureAt;
    @Column(name="latest_arrival_at",nullable=false) Instant latestArrivalAt;
    @Column(name="advertised_weight_kg",precision=12,scale=3,nullable=false) BigDecimal advertisedWeightKg;
    @Column(name="advertised_volume_m3",precision=12,scale=3,nullable=false) BigDecimal advertisedVolumeM3;
    @Column(name="remaining_weight_kg",precision=12,scale=3,nullable=false) BigDecimal remainingWeightKg;
    @Column(name="remaining_volume_m3",precision=12,scale=3,nullable=false) BigDecimal remainingVolumeM3;
    @Column(name="original_load_weight_kg",precision=12,scale=3,nullable=true) BigDecimal originalLoadWeightKg;
    @Column(name="original_load_volume_m3",precision=12,scale=3,nullable=true) BigDecimal originalLoadVolumeM3;
    @Column(name="vehicle_max_weight_snapshot",precision=12,scale=3,nullable=false) BigDecimal vehicleMaxWeightSnapshot;
    @Column(name="vehicle_max_volume_snapshot",precision=12,scale=3,nullable=false) BigDecimal vehicleMaxVolumeSnapshot;
    @Column(name="max_detour_km",precision=12,scale=3,nullable=false) BigDecimal maxDetourKm;
    @Column(name="base_price_thb",precision=14,scale=2,nullable=false) BigDecimal basePriceThb;
    @Column(name="detour_rate_thb_per_km",precision=12,scale=2,nullable=false) BigDecimal detourRateThbPerKm;
    @Column(name="status",length=20,nullable=false) String status;
    protected TripJpaEntity() {}
}
