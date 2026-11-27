package com.backhaulconnect.matching.domain;

import com.backhaulconnect.shared.domain.Capacity;
import com.backhaulconnect.shared.domain.DomainFailure;
import java.math.BigDecimal;
import java.math.MathContext;

/** Scoring accepts only eligible metrics. It never makes an ineligible candidate score zero. */
public record MatchMetrics(BigDecimal detourKm, BigDecimal sharedMaxDetourKm, BigDecimal requestMaxDetourKm,
                           BigDecimal estimatedCostThb, BigDecimal budgetThb, Capacity cargo, Capacity remaining) {
    public static final MathContext CALCULATION = MathContext.DECIMAL128;
    public static final BigDecimal HUNDRED = new BigDecimal("100");

    public MatchMetrics {
        if (detourKm == null || sharedMaxDetourKm == null || requestMaxDetourKm == null
                || estimatedCostThb == null || budgetThb == null || cargo == null || remaining == null
                || detourKm.signum() < 0 || sharedMaxDetourKm.signum() <= 0 || requestMaxDetourKm.signum() <= 0
                || sharedMaxDetourKm.compareTo(requestMaxDetourKm) > 0 || detourKm.compareTo(sharedMaxDetourKm) > 0
                || estimatedCostThb.signum() < 0 || budgetThb.signum() <= 0 || estimatedCostThb.compareTo(budgetThb) > 0
                || !remaining.contains(cargo)) throw new DomainFailure("INVALID_STATE", "Only eligible metrics may be scored");
        cargo.requirePositive();
        remaining.requirePositive();
    }

    public BigDecimal distanceScore(BigDecimal denominator) {
        if (denominator == null || denominator.signum() <= 0 || detourKm.compareTo(denominator) > 0)
            throw new IllegalArgumentException("Invalid distance score denominator");
        return BigDecimal.ONE.subtract(detourKm.divide(denominator, CALCULATION), CALCULATION);
    }

    public BigDecimal costScore() {
        return BigDecimal.ONE.subtract(estimatedCostThb.divide(budgetThb, CALCULATION), CALCULATION);
    }

    public BigDecimal capacityScore() {
        BigDecimal weight = cargo.weightKg().divide(remaining.weightKg(), CALCULATION);
        BigDecimal volume = cargo.volumeM3().divide(remaining.volumeM3(), CALCULATION);
        return weight.add(volume, CALCULATION).multiply(new BigDecimal("0.5"), CALCULATION);
    }

    public ScoreBreakdown breakdown(StrategyWeights weights, BigDecimal denominator) {
        return new ScoreBreakdown(distanceScore(denominator), costScore(), capacityScore(), weights, denominator);
    }
}
