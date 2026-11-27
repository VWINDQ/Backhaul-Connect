package com.backhaulconnect.matching.application;

import com.backhaulconnect.account.application.AccountAccess;
import com.backhaulconnect.account.domain.Permission;
import com.backhaulconnect.account.domain.User;
import com.backhaulconnect.booking.domain.validation.EligibilityPolicy;
import com.backhaulconnect.matching.domain.CandidateSet;
import com.backhaulconnect.matching.domain.MatchingCandidate;
import com.backhaulconnect.matching.domain.MatchingCandidateRepository;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.domain.DomainFailure;
import com.backhaulconnect.shipment.domain.RequestRepository;
import com.backhaulconnect.shipment.domain.ShipmentRequest;
import java.time.Clock;
import java.util.ArrayList;
import org.springframework.stereotype.Service;

@Service
public final class CandidateRetrieval {
    public record SearchContext(ShipmentRequest request, User shipper, CandidateSet candidates) {}

    private final AccountAccess access;
    private final RequestRepository requests;
    private final MatchingCandidateRepository candidates;
    private final Clock clock;
    private final EligibilityPolicy eligibility = new EligibilityPolicy();

    public CandidateRetrieval(AccountAccess access, RequestRepository requests,
                              MatchingCandidateRepository candidates, Clock clock) {
        this.access = access;
        this.requests = requests;
        this.candidates = candidates;
        this.clock = clock;
    }

    public SearchContext load(long requestId) { return load(requestId, null); }

    public SearchContext load(long requestId, Long tripId) {
        User shipper = access.require(Permission.MANAGE_REQUESTS);
        ShipmentRequest request = requests.findById(requestId)
                .orElseThrow(() -> new DomainFailure("NOT_FOUND", "Resource not found"));
        request.requireOwner(shipper.id());
        var now = Checks.now(clock);
        if (!request.isOpenAt(now) || requests.hasOutstandingBooking(requestId)) {
            throw new DomainFailure("INVALID_STATE", "Request is not open for matching");
        }
        CandidateSet retrieved = tripId == null ? candidates.find(request, now) : candidates.findOne(request, tripId, now);
        var eligible = new ArrayList<MatchingCandidate>();
        for (MatchingCandidate candidate : retrieved.candidates()) {
            try {
                eligibility.basic(candidate.trip(), request, candidate.vehicle(), candidate.carrier(),
                        shipper, now, false);
                eligible.add(candidate);
            } catch (DomainFailure ineligible) {
                // A candidate's current availability/compatibility cannot fail the whole search.
            }
        }
        return new SearchContext(request, shipper, new CandidateSet(retrieved.evaluatedCount(), eligible));
    }
}
