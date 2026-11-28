package com.backhaulconnect.matching.domain;

import java.math.BigDecimal;

public record StrategyWeights(BigDecimal distance, BigDecimal cost, BigDecimal capacity) {
    public StrategyWeights {
        if (distance == null || cost == null || capacity == null || distance.signum() < 0
                || cost.signum() < 0 || capacity.signum() < 0
                || distance.add(cost).add(capacity).compareTo(BigDecimal.ONE) != 0)
            throw new IllegalArgumentException("Weights must be nonnegative and sum to one");
    }
}
