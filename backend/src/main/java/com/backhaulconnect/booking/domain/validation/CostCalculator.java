package com.backhaulconnect.booking.domain.validation;
import com.backhaulconnect.trip.domain.PricePolicy;
import java.math.BigDecimal;
public final class CostCalculator {
    public BigDecimal estimate(PricePolicy price,RouteMetrics metrics){return price.estimate(metrics.detourKm());}
}
