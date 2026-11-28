package com.backhaulconnect.matching.domain;

import java.util.List;

public record CandidateSet(long evaluatedCount, List<MatchingCandidate> candidates) {
    public CandidateSet {
        candidates = List.copyOf(candidates);
        if (evaluatedCount < candidates.size()) throw new IllegalArgumentException("Invalid candidate count");
    }
}
