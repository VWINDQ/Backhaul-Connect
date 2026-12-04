package com.backhaulconnect;
import com.backhaulconnect.admin.domain.*;
import com.backhaulconnect.shared.domain.DomainFailure;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SuspensionPolicyTest {
    @Test void BR54_DR11_anyOpenTripOrOutstandingBookingBlocksButOpenShipperRequestAloneDoesNot() {
        var policy=new SuspensionPolicy();
        var tripFailure = assertThrows(DomainFailure.class,()->policy.requireNoOutstandingWork(new AdminRepository.OutstandingWork(1,0,0)));
        var bookingFailure = assertThrows(DomainFailure.class,()->policy.requireNoOutstandingWork(new AdminRepository.OutstandingWork(0,0,1)));
        assertEquals("ACCOUNT_HAS_OPEN_WORK", tripFailure.code());
        assertEquals("ACCOUNT_HAS_OPEN_WORK", bookingFailure.code());
        assertDoesNotThrow(()->policy.requireNoOutstandingWork(new AdminRepository.OutstandingWork(0,10,0)));
    }
}
