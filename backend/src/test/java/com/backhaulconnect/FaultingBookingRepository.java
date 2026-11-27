package com.backhaulconnect;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.shared.domain.PageSlice;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
/** Test-only failure seam after earlier Trip/Request writes in the same real MySQL transaction. */
final class FaultingBookingRepository implements BookingRepository {
    final AtomicBoolean failAccept=new AtomicBoolean();private final BookingRepository delegate;
    FaultingBookingRepository(BookingRepository delegate){this.delegate=delegate;}
    public Optional<Booking> findById(long id){return delegate.findById(id);}
    public boolean visibleTo(long id,long actor){return delegate.visibleTo(id,actor);}
    public Booking save(Booking b){if(b.status()==BookingStatus.ACCEPTED && failAccept.compareAndSet(true,false))throw new IllegalStateException("Injected acceptance persistence failure");return delegate.save(b);}
    public boolean requestBusy(long id){return delegate.requestBusy(id);}public boolean tripConfirmed(long id){return delegate.tripConfirmed(id);}
    public List<Booking> pendingForTrip(long id){return delegate.pendingForTrip(id);}public List<Booking> pendingForRequest(long id){return delegate.pendingForRequest(id);}
    public PageSlice<Booking> findOwned(long actor,int page,int size,BookingStatus status){return delegate.findOwned(actor,page,size,status);}public List<BookingStatusEvent> history(long id){return delegate.history(id);}
}
