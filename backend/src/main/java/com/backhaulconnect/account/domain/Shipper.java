package com.backhaulconnect.account.domain;
import java.util.Set;
public final class Shipper extends User {
    private static final Set<Permission> ALLOWED = Set.of(Permission.PROFILE, Permission.MANAGE_REQUESTS, Permission.SUBMIT_BOOKING, Permission.CANCEL_BOOKING, Permission.TRACK_SHIPMENT, Permission.VIEW_OWN_IMPACT);
    Shipper(Long id,String name,String email,String phone,String hash,AccountStatus status,long version) {
        super(id,name,email,phone,hash,status,version);
    }
    public Role role() { return Role.SHIPPER; }
    public boolean allows(Permission permission) { return ALLOWED.contains(permission); }
}
