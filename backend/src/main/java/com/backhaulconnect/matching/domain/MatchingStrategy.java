package com.backhaulconnect.matching.domain;

import java.math.BigDecimal;

public interface MatchingStrategy {
    StrategyType type();
    StrategyWeights weights();
    BigDecimal calculateScore(MatchMetrics metrics);
    default ScoreBreakdown breakdown(MatchMetrics metrics) {
        return metrics.breakdown(weights(), metrics.sharedMaxDetourKm());
    }
}
