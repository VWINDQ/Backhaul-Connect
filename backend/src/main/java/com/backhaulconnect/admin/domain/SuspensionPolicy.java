package com.backhaulconnect.admin.domain;

import com.backhaulconnect.shared.domain.DomainFailure;
import com.backhaulconnect.account.domain.Role;
import com.backhaulconnect.account.domain.User;

public final class SuspensionPolicy {
    /** Current actor, target and count must be read inside the same business write guard. */
    public void requireAdministratorSafety(User actor, User target, long activeAdministrators) {
        if (target.role() == Role.ADMINISTRATOR && target.isActive() && activeAdministrators <= 1) {
            throw new DomainFailure("INVALID_STATE", "Cannot suspend the last active administrator");
        }
        if (actor.id().equals(target.id())) {
            throw new DomainFailure("INVALID_STATE", "Administrators cannot suspend their own accounts");
        }
    }

    public void requireNoOutstandingWork(AdminRepository.OutstandingWork work) {
        if (work.openTrips() > 0 || work.pendingOrActiveBookings() > 0) {
            throw new DomainFailure("ACCOUNT_HAS_OPEN_WORK", "Resolve open trips and pending/active bookings before suspension");
        }
        // DR-11 explicitly permits suspended Shipper OPEN requests; they stop matching until reactivation.
    }
}
