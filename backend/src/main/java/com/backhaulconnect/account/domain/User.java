package com.backhaulconnect.account.domain;

import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.domain.DomainFailure;

public abstract sealed class User permits Carrier, Shipper, Administrator {
    private final Long id;
    private final String email;
    private final String passwordHash;
    private final long rowVersion;
    private String name;
    private String phone;
    private AccountStatus status;

    protected User(Long id, String name, String email, String phone, String passwordHash, AccountStatus status, long version) {
        if ((id != null && id <= 0) || version < 0 || status == null) throw new IllegalArgumentException("Invalid account persistence state");
        this.id = id; this.name = Checks.text(name, "name", 120); this.email = Checks.email(email);
        this.phone = Checks.phone(phone); this.passwordHash = Checks.text(passwordHash, "passwordHash", 255);
        this.status = status; this.rowVersion = version;
    }
    public static User restore(Long id, String name, String email, String phone, String hash, AccountStatus status, long version, Role role) {
        return switch (role) {
            case CARRIER -> new Carrier(id, name, email, phone, hash, status, version);
            case SHIPPER -> new Shipper(id, name, email, phone, hash, status, version);
            case ADMINISTRATOR -> new Administrator(id, name, email, phone, hash, status, version);
        };
    }
    public abstract Role role();
    public abstract boolean allows(Permission permission);
    public final void requirePermission(Permission permission) {
        requireActive();
        if (!allows(permission)) throw new DomainFailure("FORBIDDEN", "Operation not allowed for this role");
    }
    public final void requireActive() {
        if (!isActive()) throw new DomainFailure("UNAUTHENTICATED", "Authentication required");
    }
    public final void updateProfile(String name, String phone) {
        requirePermission(Permission.PROFILE);
        this.name = Checks.text(name, "name", 120); this.phone = Checks.phone(phone);
    }
    public final void suspend() { status = AccountStatus.SUSPENDED; }
    public final void reactivate() { status = AccountStatus.ACTIVE; }
    public final boolean isActive() { return status == AccountStatus.ACTIVE; }
    public final Long id() { return id; }
    public final String name() { return name; }
    public final String email() { return email; }
    public final String phone() { return phone; }
    public final String passwordHash() { return passwordHash; }
    public final AccountStatus status() { return status; }
    public final long rowVersion() { return rowVersion; }
}
