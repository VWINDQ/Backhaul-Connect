package com.backhaulconnect.account.domain;
import java.util.Set;
public final class Administrator extends User {
    private static final Set<Permission> ALLOWED = Set.of(Permission.PROFILE, Permission.ADMINISTER_ACCOUNTS, Permission.MONITOR_OPERATIONS, Permission.VIEW_SYSTEM_IMPACT);
    Administrator(Long id,String name,String email,String phone,String hash,AccountStatus status,long version) {
        super(id,name,email,phone,hash,status,version);
    }
    public Role role() { return Role.ADMINISTRATOR; }
    public boolean allows(Permission permission) { return ALLOWED.contains(permission); }
}
