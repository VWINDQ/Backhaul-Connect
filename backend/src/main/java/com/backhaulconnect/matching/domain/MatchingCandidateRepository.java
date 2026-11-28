package com.backhaulconnect.matching.domain;

import com.backhaulconnect.shipment.domain.ShipmentRequest;
import java.time.Instant;

public interface MatchingCandidateRepository {
    CandidateSet find(ShipmentRequest request, Instant now);
    CandidateSet findOne(ShipmentRequest request, long tripId, Instant now);
}
