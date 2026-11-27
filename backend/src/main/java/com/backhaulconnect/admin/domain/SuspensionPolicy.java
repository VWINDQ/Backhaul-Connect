package com.backhaulconnect.admin.domain;

import com.backhaulconnect.shared.domain.DomainFailure;

public final class SuspensionPolicy {
    public void requireNoOutstandingWork(AdminRepository.OutstandingWork work) {
        if (work.openTrips()>0 || work.pendingOrActiveBookings()>0)
            throw new DomainFailure("INVALID_STATE","Resolve open trips and pending/active bookings before suspension");
        // DR-11 explicitly permits suspended Shipper OPEN requests; they stop matching until reactivation.
    }
}
