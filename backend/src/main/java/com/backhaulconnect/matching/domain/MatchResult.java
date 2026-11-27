package com.backhaulconnect.matching.domain;

import com.backhaulconnect.booking.domain.FreightQuote;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;

/** Internal transient result; web code must project private candidate/quote data explicitly. */
public record MatchResult(MatchingCandidate candidate, FreightQuote quote, MatchMetrics metrics,
                          StrategyType strategy, BigDecimal calculationScore, ScoreBreakdown scoreBreakdown) {
    public static final Comparator<MatchResult> RANKING = Comparator.comparing(MatchResult::calculationScore).reversed()
            .thenComparing(result -> result.metrics().detourKm()).thenComparingLong(MatchResult::tripId);

    public MatchResult {
        if (candidate == null || candidate.trip().id() == null || quote == null || metrics == null || strategy == null
                || calculationScore == null || scoreBreakdown == null || calculationScore.signum() < 0
                || calculationScore.compareTo(MatchMetrics.HUNDRED) > 0)
            throw new IllegalArgumentException("Invalid eligible match result");
    }

    public java.util.List<String> explanations() {
        return java.util.List.of("DISTANCE_FACTOR=1-detour/distanceDenominatorKm",
                "COST_FACTOR=1-estimatedCostThb/budgetThb",
                "CAPACITY_FACTOR=mean(cargoWeight/remainingWeight,cargoVolume/remainingVolume)");
    }
    public long tripId() { return candidate.trip().id(); }
    public BigDecimal displayScore() { return calculationScore.setScale(2, RoundingMode.HALF_UP); }
}
