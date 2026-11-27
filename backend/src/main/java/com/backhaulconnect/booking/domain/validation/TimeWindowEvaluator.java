package com.backhaulconnect.booking.domain.validation;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.trip.domain.BackhaulTrip;
import com.backhaulconnect.shipment.domain.ShipmentRequest;
import java.math.BigDecimal;
import java.time.Instant;
public final class TimeWindowEvaluator {
    private Instant travel(Instant start,BigDecimal seconds){return start.plusNanos(seconds.movePointRight(6).longValueExact()*1000);}
    public RouteEtas evaluate(BackhaulTrip trip,ShipmentRequest request,RouteMetrics metrics){
        var window=request.plan().window();var legs=metrics.legDurationsSeconds();var arrival=travel(trip.plan().schedule().start(),legs.get(0));
        var pickup=arrival.isBefore(window.earliestPickupAt())?window.earliestPickupAt():arrival;var loaded=pickup.plusSeconds(900);
        var dropoff=travel(loaded,legs.get(1));var delivered=dropoff.plusSeconds(900);var destination=travel(delivered,legs.get(2));
        if(pickup.isAfter(window.latestPickupAt()) || delivered.isAfter(window.deliveryDeadlineAt()) || destination.isAfter(trip.plan().schedule().end()))throw new DomainFailure("INVALID_STATE","Route does not meet time windows");
        return new RouteEtas(pickup,loaded,dropoff,delivered,destination);
    }
}
