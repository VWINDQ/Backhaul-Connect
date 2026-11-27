package com.backhaulconnect.vehicle.infrastructure.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name="vehicles")
class VehicleJpaEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Version @Column(name="row_version",nullable=false) Long rowVersion;
    @Column(name="content_revision",nullable=false) long contentRevision;
    @Column(name="created_at",nullable=false) Instant createdAt;
    @Column(name="updated_at",nullable=false) Instant updatedAt;
    @Column(name="owner_id",nullable=false) long ownerId;
    @Column(name="license_plate",length=32,nullable=false) String licensePlate;
    @Column(name="vehicle_type",length=20,nullable=false) String vehicleType;
    @Column(name="max_weight_kg",precision=12,scale=3,nullable=false) BigDecimal maxWeightKg;
    @Column(name="max_volume_m3",precision=12,scale=3,nullable=false) BigDecimal maxVolumeM3;
    @Column(nullable=false) boolean active;
    @ElementCollection(fetch=FetchType.EAGER)
    @CollectionTable(name="vehicle_cargo_categories",joinColumns=@JoinColumn(name="vehicle_id"))
    @Column(name="category",nullable=false,length=20)
    @org.hibernate.annotations.BatchSize(size=50)
    Set<String> categories=new HashSet<>();
    protected VehicleJpaEntity() {}
}
