package com.backhaulconnect.matching.domain;

import java.math.BigDecimal;

public final class DistanceMatchingStrategy implements MatchingStrategy {
    private static final StrategyWeights WEIGHTS = new StrategyWeights(BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO);
    @Override public StrategyType type() { return StrategyType.DISTANCE; }
    @Override public StrategyWeights weights() { return WEIGHTS; }
    @Override public BigDecimal calculateScore(MatchMetrics metrics) {
        return metrics.distanceScore(metrics.requestMaxDetourKm()).multiply(MatchMetrics.HUNDRED, MatchMetrics.CALCULATION);
    }
    @Override public ScoreBreakdown breakdown(MatchMetrics metrics) {
        return metrics.breakdown(WEIGHTS, metrics.requestMaxDetourKm());
    }
}
