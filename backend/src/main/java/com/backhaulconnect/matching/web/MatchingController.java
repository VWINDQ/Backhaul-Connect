package com.backhaulconnect.matching.web;

import com.backhaulconnect.matching.application.MatchingService;
import com.backhaulconnect.matching.domain.StrategyType;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.web.InputValues;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/requests/{id}/matches")
public final class MatchingController {
    private final MatchingService service;
    private final MatchingProjection projection;
    public MatchingController(MatchingService service, MatchingProjection projection) {
        this.service = service;
        this.projection = projection;
    }
    @GetMapping
    public MatchingProjection.SearchView search(@PathVariable String id, @RequestParam(defaultValue="BALANCED") String strategy) {
        return projection.search(service.search(Checks.identifier(id, "id", false),
                InputValues.enumeration(StrategyType.class, strategy, "strategy")));
    }
    @GetMapping("/{tripId}/route")
    public MatchingProjection.RouteView route(@PathVariable String id, @PathVariable String tripId,
                                             @RequestParam(defaultValue="BALANCED") String strategy) {
        return projection.route(service.compare(Checks.identifier(id, "id", false), Checks.identifier(tripId, "tripId", false),
                InputValues.enumeration(StrategyType.class, strategy, "strategy")));
    }
}
