package com.backhaulconnect.matching.web;

import com.backhaulconnect.booking.domain.validation.RouteSource;
import com.backhaulconnect.matching.application.MatchingService;
import com.backhaulconnect.shared.web.LocationPrivacy;
import com.backhaulconnect.shared.web.Views;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class MatchingProjection {
    public record RouteSummary(LocationPrivacy.GeneralizedLocation origin, LocationPrivacy.GeneralizedLocation destination) {}
    public record Weights(String distance, String cost, String capacity) {}
    public record ScoreBreakdown(String distanceScore, String costScore, String capacityScore, Weights weights, String distanceDenominatorKm) {}
    public record MatchView(String tripId, String vehicleType, RouteSummary routeSummary, Views.CapacityView availableCapacity,
                            String score, String strategy, ScoreBreakdown scoreBreakdown, String estimatedCostThb,
                            String detourKm, String estimatedPickupAt, String estimatedDeliveryAt, String quoteToken, String quoteExpiresAt) {}
    public record SearchView(String requestId, String strategy, List<MatchView> items, long evaluatedCount, int eligibleCount,
                             int routingUnavailableCount, boolean partial, List<String> warnings, String evaluatedAt, List<String> sourceKinds) {}
    public record RouteView(String tripId, String originalDistanceKm, String newDistanceKm, String detourKm,
                            Object originalGeometry, Object newGeometry, List<String> legDurationsSeconds, String estimatedPickupAt,
                            String estimatedDeliveryAt, String estimatedTripArrivalAt, String estimatedCostThb, RouteSource source,
                            String computedAt, String quoteToken, String quoteExpiresAt) {}

    public MatchView match(MatchingService.SignedMatch signed) {
        var result = signed.match();
        var route = result.candidate().trip().plan().route();
        var factors = result.scoreBreakdown();
        var weights = factors.weights();
        var evidence = result.quote().evidence();
        return new MatchView(Long.toString(result.tripId()), result.candidate().vehicle().type().name(),
                new RouteSummary(LocationPrivacy.generalized(route.origin()), LocationPrivacy.generalized(route.destination())),
                Views.capacity(result.candidate().trip().remaining()), result.displayScore().toPlainString(), result.strategy().name(),
                new ScoreBreakdown(factors.distanceScore().toPlainString(), factors.costScore().toPlainString(),
                        factors.capacityScore().toPlainString(), new Weights(weights.distance().toPlainString(),
                        weights.cost().toPlainString(), weights.capacity().toPlainString()), factors.distanceDenominatorKm().toPlainString()),
                result.quote().amountThb().toPlainString(), evidence.metrics().detourKm().toPlainString(),
                Views.instant(evidence.etas().pickupStartAt()), Views.instant(evidence.etas().deliveryCompleteAt()),
                signed.quoteToken(), Views.instant(signed.quoteExpiresAt()));
    }

    public SearchView search(MatchingService.SignedSearch signed) {
        var result = signed.search();
        return new SearchView(Long.toString(result.requestId()), result.strategy().name(), signed.items().stream().map(this::match).toList(),
                result.evaluatedCount(), result.eligibleCount(), result.routingUnavailableCount(), result.partial(),
                result.warnings(), Views.instant(result.evaluatedAt()), result.sourceKinds());
    }

    public RouteView route(MatchingService.SignedMatch signed) {
        var quote = signed.match().quote();
        var metrics = quote.evidence().metrics();
        var etas = quote.evidence().etas();
        // Whole provider geometry contains private Carrier endpoints. No unsafe coordinate trimming.
        return new RouteView(Long.toString(signed.match().tripId()), metrics.originalDistanceKm().toPlainString(),
                metrics.newDistanceKm().toPlainString(), metrics.detourKm().toPlainString(), null, null,
                metrics.legDurationsSeconds().stream().map(java.math.BigDecimal::toPlainString).toList(),
                Views.instant(etas.pickupStartAt()), Views.instant(etas.deliveryCompleteAt()), Views.instant(etas.tripArrivalAt()),
                quote.amountThb().toPlainString(), metrics.source(), Views.instant(metrics.computedAt()),
                signed.quoteToken(), Views.instant(signed.quoteExpiresAt()));
    }
}
