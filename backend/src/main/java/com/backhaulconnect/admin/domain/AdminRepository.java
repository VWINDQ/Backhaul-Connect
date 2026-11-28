package com.backhaulconnect.admin.domain;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.trip.domain.TripStatus;
import java.math.BigDecimal;
import java.time.Instant;

/** Dedicated operational read models; no owner entity or credential is returned. */
public interface AdminRepository {
    record UserSummary(long id,String name,String email,String phone,Role role,AccountStatus status,long rowVersion) {}
    record TripSummary(long id,long vehicleId,Location origin,Location destination,Instant departureAt,Instant latestArrivalAt,
                       Capacity remainingCapacity,TripStatus status,long rowVersion) {}
    record RequestSummary(long id,ShipmentPlan plan,RequestStatus status,long rowVersion) {}
    record BookingSummary(long id,long tripId,long requestId,BookingStatus status,BookingInputSnapshot input,
                          BigDecimal quotedAmountThb,Instant createdAt,Instant acceptedAt,Instant deliveredAt,long rowVersion) {}
    record OutstandingWork(long openTrips,long openRequests,long pendingOrActiveBookings) {}
    PageSlice<UserSummary> users(int page,int size,AccountStatus status);
    PageSlice<TripSummary> trips(int page,int size,TripStatus status,Instant now);
    PageSlice<RequestSummary> requests(int page,int size,RequestStatus status,Instant now);
    PageSlice<BookingSummary> bookings(int page,int size,BookingStatus status);
    OutstandingWork outstanding(long userId);
    long activeAdministratorCount();
}
