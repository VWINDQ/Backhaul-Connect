package com.backhaulconnect.shared.application;
import java.time.Instant;
/** Caller holds DomainWrites; implementation coordinates dependent booking cleanup without module cycles. */
public interface ResourceExpiry {
    boolean expireTrip(long id,Instant now);
    boolean expireRequest(long id,Instant now);
    boolean expireVehicleWork(long vehicleId,Instant now);
}
