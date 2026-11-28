package com.backhaulconnect.matching.domain;

import com.backhaulconnect.account.domain.User;
import com.backhaulconnect.trip.domain.BackhaulTrip;
import com.backhaulconnect.vehicle.domain.Vehicle;

public record MatchingCandidate(BackhaulTrip trip, Vehicle vehicle, User carrier) {}
