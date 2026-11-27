package com.backhaulconnect.account.application;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.shared.application.DomainWrites;
import com.backhaulconnect.shared.domain.*;
import org.springframework.stereotype.Service;

@Service
public final class AccountService {
    private final AccountRepository accounts;
    private final PasswordHasher passwords;
    private final DomainWrites writes;
    private final AccountAccess access;
    private final AccountValidation validation;
    public AccountService(AccountRepository accounts, PasswordHasher passwords, DomainWrites writes, AccountAccess access, AccountValidation validation) {
        this.accounts = accounts; this.passwords = passwords; this.writes = writes; this.access = access; this.validation = validation;
    }
    public User register(String name, String email, String phone, String password, String roleText) {
        Role role;
        try { role = Role.valueOf(roleText); }
        catch (RuntimeException invalid) { throw DomainFailure.invalid("role", "Choose CARRIER or SHIPPER"); }
        if (role == Role.ADMINISTRATOR) throw DomainFailure.invalid("role", "Choose CARRIER or SHIPPER");
        Checks.password(password);
        String canonicalEmail = validation.canonicalEmail(email);
        // Hashing is deliberately outside the global write guard.
        User candidate = User.restore(null, name, canonicalEmail, phone, passwords.hash(password), AccountStatus.ACTIVE, 0, role);
        return writes.execute(() -> {
            if (accounts.findByEmail(canonicalEmail).isPresent()) throw new DomainFailure("DUPLICATE_EMAIL", "Email already registered");
            return accounts.save(candidate);
        });
    }
    public User me() { return access.require(Permission.PROFILE); }
    public User updateProfile(String name, String phone, long version) {
        return writes.execute(() -> {
            User actor = access.require(Permission.PROFILE);
            Checks.version(version, actor.rowVersion());
            actor.updateProfile(name == null ? actor.name() : name, phone == null ? actor.phone() : phone);
            return accounts.save(actor);
        });
    }
}
