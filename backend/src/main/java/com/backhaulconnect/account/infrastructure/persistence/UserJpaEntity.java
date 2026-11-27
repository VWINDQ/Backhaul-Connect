package com.backhaulconnect.account.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
class UserJpaEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @Column(nullable=false,length=120) String name;
    @Column(nullable=false,length=254,unique=true) String email;
    @Column(nullable=false,length=32) String phone;
    @Column(name="password_hash",nullable=false,length=255) String passwordHash;
    @Column(nullable=false,length=20) String role;
    @Column(nullable=false,length=16) String status;
    @Version @Column(name="row_version",nullable=false) Long rowVersion;
    @Column(name="created_at",nullable=false) Instant createdAt;
    @Column(name="updated_at",nullable=false) Instant updatedAt;
    protected UserJpaEntity() {}
}
