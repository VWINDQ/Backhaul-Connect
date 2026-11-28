package com.backhaulconnect.matching.domain;

import java.math.BigDecimal;

public final class CostMatchingStrategy implements MatchingStrategy {
    private static final StrategyWeights WEIGHTS = new StrategyWeights(BigDecimal.ZERO, BigDecimal.ONE, BigDecimal.ZERO);
    @Override public StrategyType type() { return StrategyType.COST; }
    @Override public StrategyWeights weights() { return WEIGHTS; }
    @Override public BigDecimal calculateScore(MatchMetrics metrics) {
        return metrics.costScore().multiply(MatchMetrics.HUNDRED, MatchMetrics.CALCULATION);
    }
}
