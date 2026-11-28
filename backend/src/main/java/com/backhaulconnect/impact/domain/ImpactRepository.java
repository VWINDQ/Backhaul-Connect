package com.backhaulconnect.impact.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public interface ImpactRepository {
    enum Scope { CARRIER, SHIPPER, SYSTEM }
    record Snapshot(List<ImpactSample> completed, Long matchingCohortSize, Long successfulMatches,
                    Map<String,Long> cohortSuccessesBySource) {
        public Snapshot { completed = List.copyOf(completed); cohortSuccessesBySource = Map.copyOf(cohortSuccessesBySource); }
    }
    Snapshot snapshot(Scope scope, long actorId, Instant from, Instant to, Instant asOf);
}
