package com.backhaulconnect.booking.domain.validation;
import com.backhaulconnect.shared.domain.Location;
/** Provider port; Phase 4 production adapter is explicitly unavailable. Never call inside a write guard. */
public interface RoutingService {
    RouteMetrics compare(Location origin,Location pickup,Location dropoff,Location destination);
}
