package com.backhaulconnect.matching.application;

import com.backhaulconnect.shared.domain.DomainFailure;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Single-instance MVP admission limit; both expensive endpoints share each actor's allowance. */
@Component
public final class MatchingRateLimit {
    private record Window(long minute, int count) {}
    private final Map<Long, Window> windows = new HashMap<>();
    private final Clock clock;
    private final int limit;

    public MatchingRateLimit(Clock clock, @Value("${backhaul.rate-limit.matching-per-minute:12}") int limit) {
        if (limit < 1 || limit > 1000) throw new IllegalArgumentException("Invalid matching limit");
        this.clock = clock;
        this.limit = limit;
    }

    public synchronized void acquire(long actorId) {
        long minute = clock.instant().getEpochSecond() / 60;
        if (windows.size() >= 10000) windows.entrySet().removeIf(entry -> entry.getValue().minute() != minute);
        var previous = windows.get(actorId);
        if (previous == null && windows.size() >= 10000)
            throw new DomainFailure("RATE_LIMITED", "Matching is busy; please retry later");
        int count = previous == null || previous.minute() != minute ? 1 : Math.min(limit + 1, previous.count() + 1);
        windows.put(actorId, new Window(minute, count));
        if (count > limit) throw new DomainFailure("RATE_LIMITED", "Matching limit reached; please retry later");
    }
}
