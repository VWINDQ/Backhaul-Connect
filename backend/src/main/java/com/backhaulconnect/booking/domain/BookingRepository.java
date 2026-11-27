package com.backhaulconnect.booking.domain;
import com.backhaulconnect.shared.domain.PageSlice;
import java.util.*;
public interface BookingRepository {
    Optional<Booking> findById(long id);
    boolean visibleTo(long id,long actorId);
    Booking save(Booking booking);
    boolean requestBusy(long requestId);
    boolean tripConfirmed(long tripId);
    List<Booking> pendingForTrip(long tripId);
    List<Booking> pendingForRequest(long requestId);
    PageSlice<Booking> findOwned(long actor,int page,int size,BookingStatus status);
    List<BookingStatusEvent> history(long bookingId);
}
