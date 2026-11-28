package com.backhaulconnect.matching.application;

import com.backhaulconnect.booking.application.BookingValidation;
import com.backhaulconnect.booking.domain.FreightQuote;
import com.backhaulconnect.matching.domain.*;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.domain.DomainFailure;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public final class MatchingEngine {
    public record SearchResult(long requestId, StrategyType strategy, List<MatchResult> items,
                               long evaluatedCount, int eligibleCount, int routingUnavailableCount,
                               boolean partial, List<String> warnings, Instant evaluatedAt, List<String> sourceKinds) {
        public SearchResult { items = List.copyOf(items); warnings = List.copyOf(warnings); sourceKinds = List.copyOf(sourceKinds); }
    }

    private final CandidateRetrieval retrieval;
    private final BookingValidation validation;
    private final StrategyCatalog strategies;
    private final Clock clock;

    public MatchingEngine(CandidateRetrieval retrieval, BookingValidation validation, StrategyCatalog strategies, Clock clock) {
        this.retrieval = retrieval;
        this.validation = validation;
        this.strategies = strategies;
        this.clock = clock;
    }

    private void requireCurrentRequest(CandidateRetrieval.SearchContext context) {
        if (!context.request().isOpenAt(Checks.now(clock)))
            throw new DomainFailure("INVALID_STATE", "Request is no longer open for matching");
    }

    private MatchResult evaluate(CandidateRetrieval.SearchContext context, MatchingCandidate candidate,
                                 MatchingStrategy strategy) {
        var route = validation.acquire(candidate.trip(), context.request()); // No database transaction is active here.
        var evaluated = validation.evaluate(candidate.trip(), context.request(), route);
        var request = context.request();
        var trip = candidate.trip();
        var metrics = new MatchMetrics(route.detourKm(), trip.plan().maxDetourKm().min(request.plan().maxDetourKm()),
                request.plan().maxDetourKm(), evaluated.amountThb(), request.plan().budgetThb(),
                request.plan().cargo().capacity(), trip.remaining());
        var quote = new FreightQuote(evaluated.amountThb(), evaluated.evidence().evaluatedAt(), trip.contentRevision(),
                request.contentRevision(), candidate.vehicle().contentRevision(), trip.plan().price(), evaluated.evidence());
        return new MatchResult(candidate, quote, metrics, strategy.type(), strategy.calculateScore(metrics), strategy.breakdown(metrics));
    }

    private boolean materialSnapshotMatches(MatchResult result, MatchingCandidate current,
                                            CandidateRetrieval.SearchContext request) {
        return current != null && result.quote().tripRevision() == current.trip().contentRevision()
                && result.quote().vehicleRevision() == current.vehicle().contentRevision()
                && result.quote().requestRevision() == request.request().contentRevision();
    }

    public SearchResult search(long requestId, StrategyType requested) {
        var context = retrieval.load(requestId);
        var strategy = strategies.resolve(requested);
        var results = new ArrayList<MatchResult>();
        int attempted = 0;
        int unavailable = 0;
        for (MatchingCandidate candidate : context.candidates().candidates()) {
            requireCurrentRequest(context);
            try {
                validation.basic(candidate.trip(), context.request(), candidate.vehicle(), candidate.carrier(), context.shipper(), false);
            } catch (DomainFailure ineligible) {
                continue;
            }
            attempted++;
            try {
                results.add(evaluate(context, candidate, strategy));
            } catch (DomainFailure failure) {
                if (failure.code().equals("ROUTING_UNAVAILABLE")) unavailable++;
                else if (!failure.code().equals("INVALID_STATE") && !failure.code().equals("VALIDATION_ERROR")) throw failure;
            }
        }

        // No write lock or transaction spans routing. Discard stale results with one fresh batch, not N+1 reads.
        var current = retrieval.load(requestId);
        if (current.request().contentRevision() != context.request().contentRevision())
            throw new DomainFailure("INVALID_STATE", "Request changed during matching; refresh before continuing");
        Map<Long, MatchingCandidate> currentById = current.candidates().candidates().stream()
                .collect(Collectors.toMap(candidate -> candidate.trip().id(), Function.identity()));
        int beforeRefresh = results.size();
        results.removeIf(result -> !materialSnapshotMatches(result, currentById.get(result.tripId()), current));
        if (attempted > 0 && unavailable == attempted)
            throw new DomainFailure("ROUTING_UNAVAILABLE", "All attempted route evaluations are unavailable");
        results.sort(MatchResult.RANKING);
        var warnings = new ArrayList<String>();
        if (unavailable > 0) warnings.add("ROUTING_UNAVAILABLE_FOR_SOME_CANDIDATES");
        if (results.size() < beforeRefresh) warnings.add("CANDIDATES_CHANGED_DURING_EVALUATION");
        var kinds = new TreeSet<String>();
        results.forEach(result -> kinds.add(result.quote().evidence().metrics().source().kind().name()));
        return new SearchResult(requestId, strategy.type(), results, context.candidates().evaluatedCount(), results.size(),
                unavailable, unavailable > 0, warnings, Checks.now(clock), List.copyOf(kinds));
    }

    public MatchResult compare(long requestId, long tripId, StrategyType requested) {
        var context = retrieval.load(requestId, tripId);
        var candidate = context.candidates().candidates().stream().findFirst()
                .orElseThrow(() -> new DomainFailure("INVALID_STATE", "Candidate is no longer eligible"));
        requireCurrentRequest(context);
        validation.basic(candidate.trip(), context.request(), candidate.vehicle(), candidate.carrier(), context.shipper(), false);
        MatchResult result;
        try {
            result = evaluate(context, candidate, strategies.resolve(requested));
        } catch (DomainFailure failure) {
            if (failure.code().equals("VALIDATION_ERROR") || failure.code().equals("INVALID_STATE"))
                throw new DomainFailure("INVALID_STATE", "Candidate is no longer eligible");
            throw failure;
        }
        var refreshed = retrieval.load(requestId, tripId);
        var current = refreshed.candidates().candidates().stream().findFirst().orElse(null);
        if (!materialSnapshotMatches(result, current, refreshed))
            throw new DomainFailure("INVALID_STATE", "Candidate changed during evaluation; refresh before continuing");
        return result;
    }
}
