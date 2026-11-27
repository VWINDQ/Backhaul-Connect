package com.backhaulconnect.impact.domain;

import java.math.BigDecimal;

/** Reviewed optional inputs, never inferred from routes or automatically seeded. */
public record ImpactBaseline(BigDecimal referenceCostThb, BigDecimal avoidedSeparateDistanceKm,
                             BigDecimal originalFactor, BigDecimal separateFactor, BigDecimal loadedFactor,
                             String costSource, String emissionSource, String assumptions, String sourceKind) {
    public ImpactBaseline {
        if (referenceCostThb != null && referenceCostThb.signum() < 0
                || avoidedSeparateDistanceKm != null && avoidedSeparateDistanceKm.signum() < 0)
            throw new IllegalArgumentException("Negative baseline input");
        for (var factor : new BigDecimal[]{originalFactor, separateFactor, loadedFactor})
            if (factor != null && factor.signum() <= 0) throw new IllegalArgumentException("Nonpositive factor");
        if (assumptions == null || assumptions.isBlank() || sourceKind == null || !java.util.Set.of("SYNTHETIC", "REFERENCED").contains(sourceKind))
            throw new IllegalArgumentException("Baseline provenance required");
        if (referenceCostThb != null && (costSource == null || costSource.isBlank()))
            throw new IllegalArgumentException("Cost provenance required");
        if ((avoidedSeparateDistanceKm != null || originalFactor != null || separateFactor != null || loadedFactor != null)
                && (emissionSource == null || emissionSource.isBlank()))
            throw new IllegalArgumentException("Emission provenance required");
    }
    public boolean completeEmissions() {
        return avoidedSeparateDistanceKm != null && originalFactor != null && separateFactor != null && loadedFactor != null;
    }
}
