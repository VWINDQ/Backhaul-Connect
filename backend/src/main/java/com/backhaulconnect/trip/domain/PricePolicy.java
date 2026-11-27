package com.backhaulconnect.trip.domain;
import com.backhaulconnect.shared.domain.DomainFailure;
import java.math.*;
public record PricePolicy(BigDecimal basePriceThb,BigDecimal detourRateThbPerKm) {
    public PricePolicy {
        if(basePriceThb==null || detourRateThbPerKm==null || basePriceThb.signum()<0 || detourRateThbPerKm.signum()<0 || basePriceThb.scale()>2 || detourRateThbPerKm.scale()>2)
            throw DomainFailure.invalid("price","Price/rate must be nonnegative with at most 2 decimals");
        basePriceThb=basePriceThb.setScale(2);detourRateThbPerKm=detourRateThbPerKm.setScale(2);
        if(basePriceThb.precision()>14 || detourRateThbPerKm.precision()>12) throw DomainFailure.invalid("price","Price/rate exceeds storage range");
    }
    public BigDecimal estimate(BigDecimal canonicalDetourKm) {
        if(canonicalDetourKm==null || canonicalDetourKm.signum()<0 || canonicalDetourKm.scale()>3) throw DomainFailure.invalid("detourKm","Invalid canonical detour");
        BigDecimal amount=basePriceThb.add(canonicalDetourKm.multiply(detourRateThbPerKm)).setScale(2,RoundingMode.HALF_UP);
        if(amount.precision()>14) throw DomainFailure.invalid("price","Derived amount exceeds storage range");
        return amount;
    }
}
