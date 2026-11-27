package com.backhaulconnect.trip.domain;
import com.backhaulconnect.shared.domain.PageSlice;
import com.backhaulconnect.shared.domain.TimeRange;
import java.time.Instant;
import java.util.*;
public interface TripRepository {
    Optional<BackhaulTrip> findById(long id);
    BackhaulTrip save(BackhaulTrip trip);
    PageSlice<BackhaulTrip> findOwned(long ownerId,int page,int size,TripStatus status,Instant now);
    boolean hasOutstandingBooking(long tripId);
    boolean scheduleBlocked(long vehicleId,TimeRange range,Long excludingId,Instant now);
    List<BackhaulTrip> findForVehicle(long vehicleId);
    List<BackhaulTrip> findDue(Instant now,int limit);
}
