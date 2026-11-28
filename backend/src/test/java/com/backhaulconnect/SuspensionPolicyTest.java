package com.backhaulconnect;
import com.backhaulconnect.admin.domain.*;
import com.backhaulconnect.shared.domain.DomainFailure;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SuspensionPolicyTest {
    @Test void BR54_DR11_anyOpenTripOrOutstandingBookingBlocksButOpenShipperRequestAloneDoesNot() {
        var policy=new SuspensionPolicy();
        assertThrows(DomainFailure.class,()->policy.requireNoOutstandingWork(new AdminRepository.OutstandingWork(1,0,0)));
        assertThrows(DomainFailure.class,()->policy.requireNoOutstandingWork(new AdminRepository.OutstandingWork(0,0,1)));
        assertDoesNotThrow(()->policy.requireNoOutstandingWork(new AdminRepository.OutstandingWork(0,10,0)));
    }
}
