package com.backhaulconnect.trip.domain;

import java.util.List;

public record TripCandidateSet(long evaluatedCount, List<BackhaulTrip> trips) {
    public TripCandidateSet { trips = List.copyOf(trips); }
}
