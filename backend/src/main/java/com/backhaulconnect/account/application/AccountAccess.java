package com.backhaulconnect.account.application;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.shared.domain.DomainFailure;
import org.springframework.stereotype.Service;

@Service
public final class AccountAccess {
    private final AccountRepository accounts;
    private final AuthenticationContext authentication;
    public AccountAccess(AccountRepository accounts, AuthenticationContext authentication) {
        this.accounts = accounts; this.authentication = authentication;
    }
    public User require(Permission permission) {
        User actor = accounts.findByEmail(authentication.currentSubject())
                .orElseThrow(() -> new DomainFailure("UNAUTHENTICATED", "Authentication required"));
        actor.requirePermission(permission);
        return actor;
    }
}
