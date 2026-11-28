package com.backhaulconnect.matching.domain;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Immutable strategy registry; there is no process-wide mutable current strategy. */
public final class StrategyCatalog {
    private final Map<StrategyType, MatchingStrategy> strategies;
    public StrategyCatalog(List<MatchingStrategy> available) {
        var registered = new EnumMap<StrategyType, MatchingStrategy>(StrategyType.class);
        for (MatchingStrategy strategy : available) {
            if (registered.put(strategy.type(), strategy) != null) throw new IllegalArgumentException("Duplicate matching strategy");
        }
        if (registered.size() != StrategyType.values().length) throw new IllegalArgumentException("Missing matching strategy");
        strategies = Map.copyOf(registered);
    }
    public MatchingStrategy resolve(StrategyType requested) {
        return strategies.get(requested == null ? StrategyType.BALANCED : requested);
    }
}
