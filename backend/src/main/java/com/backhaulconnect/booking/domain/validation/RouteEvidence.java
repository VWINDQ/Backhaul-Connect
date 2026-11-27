package com.backhaulconnect.booking.domain.validation;
import com.backhaulconnect.shared.domain.DomainFailure;
import java.time.Instant;
public record RouteEvidence(RouteMetrics metrics,RouteEtas etas,Instant evaluatedAt) {
    public RouteEvidence {
        if(metrics==null || etas==null || evaluatedAt==null || evaluatedAt.getNano()%1000!=0 || metrics.computedAt().isAfter(evaluatedAt))throw DomainFailure.invalid("routeEvidence","Invalid evidence timestamp");
        var times=java.util.List.of(etas.pickupStartAt(),etas.pickupCompleteAt(),etas.dropoffArrivalAt(),etas.deliveryCompleteAt(),etas.tripArrivalAt());
        if(times.stream().anyMatch(t->t.getNano()%1000!=0)
            || !etas.pickupStartAt().plusSeconds(900).equals(etas.pickupCompleteAt())
            || !etas.pickupCompleteAt().plusNanos(metrics.legDurationsSeconds().get(1).movePointRight(6).longValueExact()*1000).equals(etas.dropoffArrivalAt())
            || !etas.dropoffArrivalAt().plusSeconds(900).equals(etas.deliveryCompleteAt())
            || !etas.deliveryCompleteAt().plusNanos(metrics.legDurationsSeconds().get(2).movePointRight(6).longValueExact()*1000).equals(etas.tripArrivalAt()))throw DomainFailure.invalid("routeEvidence","Inconsistent ETA equations");
    }
}
