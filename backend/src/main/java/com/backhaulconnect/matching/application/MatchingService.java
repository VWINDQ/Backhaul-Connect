package com.backhaulconnect.matching.application;

import com.backhaulconnect.account.application.AccountAccess;
import com.backhaulconnect.account.domain.Permission;
import com.backhaulconnect.booking.application.BookingValidation;
import com.backhaulconnect.matching.domain.*;
import com.backhaulconnect.shared.domain.DomainFailure;
import com.backhaulconnect.shipment.domain.RequestRepository;
import com.backhaulconnect.shipment.domain.ShipmentRequest;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public final class MatchingService {
    public record SignedMatch(MatchResult match, String quoteToken, Instant quoteExpiresAt) {}
    public record SignedSearch(MatchingEngine.SearchResult search, List<SignedMatch> items) {}
    private final AccountAccess access;
    private final MatchingRateLimit limits;
    private final MatchingEngine engine;
    private final BookingValidation quotes;
    private final RequestRepository requests;

    public MatchingService(AccountAccess access, MatchingRateLimit limits, MatchingEngine engine,
                           BookingValidation quotes, RequestRepository requests) {
        this.access = access;
        this.limits = limits;
        this.engine = engine;
        this.quotes = quotes;
        this.requests = requests;
    }

    private SignedMatch sign(long actorId, ShipmentRequest request, MatchResult match) {
        if (request.contentRevision() != match.quote().requestRevision())
            throw new DomainFailure("INVALID_STATE", "Request changed; refresh before continuing");
        var token = quotes.issue(actorId, match.candidate().trip(), request, match.candidate().vehicle(),
                new BookingValidation.Validated(match.quote().evidence(), match.quote().amountThb()));
        var claims = quotes.verify(token, actorId, request.id(), match.tripId());
        return new SignedMatch(match, token, claims.expiresAt());
    }

    public SignedSearch search(long requestId, StrategyType strategy) {
        var actor = access.require(Permission.MANAGE_REQUESTS);
        limits.acquire(actor.id());
        var result = engine.search(requestId, strategy);
        var request = requests.findById(requestId).orElseThrow(() -> new DomainFailure("NOT_FOUND", "Resource not found"));
        request.requireOwner(actor.id());
        return new SignedSearch(result, result.items().stream().map(match -> sign(actor.id(), request, match)).toList());
    }

    public SignedMatch compare(long requestId, long tripId, StrategyType strategy) {
        var actor = access.require(Permission.MANAGE_REQUESTS);
        limits.acquire(actor.id());
        var result = engine.compare(requestId, tripId, strategy);
        var request = requests.findById(requestId).orElseThrow(() -> new DomainFailure("NOT_FOUND", "Resource not found"));
        request.requireOwner(actor.id());
        return sign(actor.id(), request, result);
    }
}
