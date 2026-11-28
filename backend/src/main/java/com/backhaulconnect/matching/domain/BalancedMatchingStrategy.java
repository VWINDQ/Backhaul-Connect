package com.backhaulconnect.matching.domain;

import java.math.BigDecimal;

public final class BalancedMatchingStrategy implements MatchingStrategy {
    private static final StrategyWeights WEIGHTS = new StrategyWeights(new BigDecimal("0.45"), new BigDecimal("0.35"), new BigDecimal("0.20"));
    @Override public StrategyType type() { return StrategyType.BALANCED; }
    @Override public StrategyWeights weights() { return WEIGHTS; }
    @Override public BigDecimal calculateScore(MatchMetrics metrics) {
        return metrics.distanceScore(metrics.sharedMaxDetourKm()).multiply(WEIGHTS.distance(), MatchMetrics.CALCULATION)
                .add(metrics.costScore().multiply(WEIGHTS.cost(), MatchMetrics.CALCULATION), MatchMetrics.CALCULATION)
                .add(metrics.capacityScore().multiply(WEIGHTS.capacity(), MatchMetrics.CALCULATION), MatchMetrics.CALCULATION)
                .multiply(MatchMetrics.HUNDRED, MatchMetrics.CALCULATION);
    }
}
