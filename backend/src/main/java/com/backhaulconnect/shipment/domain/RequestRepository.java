package com.backhaulconnect.shipment.domain;
import com.backhaulconnect.shared.domain.PageSlice;
import java.time.Instant;
import java.util.*;
public interface RequestRepository {
    Optional<ShipmentRequest> findById(long id);
    ShipmentRequest save(ShipmentRequest request);
    PageSlice<ShipmentRequest> findOwned(long shipperId,int page,int size,RequestStatus status,Instant now);
    boolean hasOutstandingBooking(long requestId);
    List<ShipmentRequest> findDue(Instant now,int limit);
}
