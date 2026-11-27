package com.backhaulconnect.matching.domain;

import java.math.BigDecimal;

public record ScoreBreakdown(BigDecimal distanceScore, BigDecimal costScore, BigDecimal capacityScore,
                             StrategyWeights weights, BigDecimal distanceDenominatorKm) {}
