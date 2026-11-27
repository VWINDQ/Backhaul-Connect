package com.backhaulconnect.account.infrastructure;

import com.backhaulconnect.account.application.PasswordHasher;
import com.backhaulconnect.account.application.AccountValidation;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.shared.application.DomainWrites;
import com.backhaulconnect.shared.domain.Checks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Trusted opt-in startup provisioning; never promotes an existing non-admin account. */
@Component
public final class AdminBootstrap implements ApplicationRunner {
    private final AccountRepository accounts;
    private final PasswordHasher passwords;
    private final DomainWrites writes;
    private final AccountValidation validation;
    private final String email, password, name, phone;

    public AdminBootstrap(AccountRepository accounts, PasswordHasher passwords, DomainWrites writes, AccountValidation validation,
            @Value("${BACKHAUL_ADMIN_EMAIL:}") String email,
            @Value("${BACKHAUL_ADMIN_PASSWORD:}") String password,
            @Value("${BACKHAUL_ADMIN_NAME:Administrator}") String name,
            @Value("${BACKHAUL_ADMIN_PHONE:}") String phone) {
        this.accounts=accounts; this.passwords=passwords; this.writes=writes;
        this.validation=validation;
        this.email=email; this.password=password; this.name=name; this.phone=phone;
    }

    @Override public void run(ApplicationArguments arguments) {
        if(email.isBlank() && password.isBlank() && phone.isBlank()) return;
        if(email.isBlank() || password.isBlank() || phone.isBlank())
            throw new IllegalStateException("Incomplete admin bootstrap environment");
        Checks.password(password);
        User candidate=User.restore(null,name,validation.canonicalEmail(email),phone,passwords.hash(password),AccountStatus.ACTIVE,0,Role.ADMINISTRATOR);
        writes.execute(() -> {
            var existing=accounts.findByEmail(candidate.email());
            if(existing.isPresent()) {
                if(existing.get().role()!=Role.ADMINISTRATOR)
                    throw new IllegalStateException("Admin bootstrap conflicts with an existing non-admin account");
                // Existing admin credentials/status are never reset by restarting the application.
                return existing.get();
            }
            return accounts.save(candidate);
        });
    }
}
