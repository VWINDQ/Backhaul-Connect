package com.backhaulconnect.booking.domain.validation;
import com.backhaulconnect.shared.domain.*;
import java.math.*;
import java.time.Instant;
import java.util.List;
public record RouteMetrics(RouteSource source,Instant computedAt,BigDecimal originalDistanceKm,BigDecimal newDistanceKm,BigDecimal originalDurationSeconds,List<BigDecimal> legDurationsSeconds,Geometry originalGeometry,Geometry newGeometry) {
    public RouteMetrics {
        if(source==null || computedAt==null || computedAt.getNano()%1000!=0)throw DomainFailure.invalid("routeMetrics","Source and microsecond timestamp required");
        originalDistanceKm=canonical(originalDistanceKm,3,12,"originalDistanceKm");newDistanceKm=canonical(newDistanceKm,3,12,"newDistanceKm");originalDurationSeconds=canonical(originalDurationSeconds,6,15,"originalDurationSeconds");
        if(legDurationsSeconds==null || legDurationsSeconds.size()!=3)throw DomainFailure.invalid("legDurationsSeconds","Exactly three legs required");
        legDurationsSeconds=legDurationsSeconds.stream().map(v->canonical(v,6,15,"legDurationsSeconds")).toList();
    }
    private static BigDecimal canonical(BigDecimal value,int scale,int precision,String field){
        if(value==null || value.signum()<0)throw DomainFailure.invalid(field,"Nonnegative route metric required");
        var canonical=value.setScale(scale,RoundingMode.HALF_UP);if(canonical.precision()>precision)throw DomainFailure.invalid(field,"Metric overflow");return canonical;
    }
    public BigDecimal detourKm(){return newDistanceKm.subtract(originalDistanceKm).max(BigDecimal.ZERO).setScale(3);}
}
