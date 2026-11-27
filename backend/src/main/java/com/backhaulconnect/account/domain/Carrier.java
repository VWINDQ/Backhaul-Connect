package com.backhaulconnect.account.domain;
import java.util.Set;
public final class Carrier extends User {
    private static final Set<Permission> ALLOWED = Set.of(Permission.PROFILE, Permission.MANAGE_VEHICLES, Permission.MANAGE_TRIPS, Permission.REVIEW_BOOKING, Permission.CANCEL_BOOKING, Permission.TRACK_SHIPMENT, Permission.UPDATE_SHIPMENT, Permission.VIEW_OWN_IMPACT);
    Carrier(Long id,String name,String email,String phone,String hash,AccountStatus status,long version) {
        super(id,name,email,phone,hash,status,version);
    }
    public Role role() { return Role.CARRIER; }
    public boolean allows(Permission permission) { return ALLOWED.contains(permission); }
}
