package com.backhaulconnect.booking.infrastructure;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.shared.domain.*;
import org.springframework.stereotype.Component;
@Component
public final class UnavailableRoutingService implements RoutingService {
    public RouteMetrics compare(Location origin,Location pickup,Location dropoff,Location destination){throw new DomainFailure("ROUTING_UNAVAILABLE","Routing provider is not configured for Phase 4");}
}
