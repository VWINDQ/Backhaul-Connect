package com.backhaulconnect;

import com.backhaulconnect.matching.application.MatchingEngine;
import com.backhaulconnect.matching.domain.*;
import com.backhaulconnect.routing.infrastructure.FixtureRoutingService;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.booking.domain.validation.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import static org.junit.jupiter.api.Assertions.*;

class MatchingEngineIT extends BookingHttpSupport {
    @Autowired MatchingEngine engine;
    @Autowired com.backhaulconnect.shared.application.DomainWrites writes;

    private <T> T as(MockHttpSession session, java.util.function.Supplier<T> action) {
        SecurityContextHolder.setContext((SecurityContext)session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
        try { return action.get(); } finally { SecurityContextHolder.clearContext(); }
    }

    private String trip(MockHttpSession carrier,String latitude,String weight,String volume,String base) throws Exception {
        String vehicle = vehicle(carrier);
        var body = tripBody(vehicle);
        body.put("origin",location("Synthetic fixture origin",latitude,"99"));
        body.put("advertisedCapacity",capacity(weight,volume));body.put("basePriceThb",base);
        return expect(201,call("POST","/api/v1/trips",body,carrier)).get("id").asString();
    }

    record Fixture(Scenario scenario,String a,String b,String c,String d) {}
    private Fixture fixture() throws Exception {
        var s = scenario();
        String b = trip(s.carrier(),"18.8","375","1.5","800");
        String c = trip(s.carrier(),"18.9","200","1.8","790");
        String d = trip(s.carrier(),"19","900","4","700");
        routing.delegate = new FixtureRoutingService("routing/phase5-demo.json",json,clock);
        return new Fixture(s,s.trip(),b,c,d);
    }
    private MatchingEngine.SearchResult search(Fixture fixture,StrategyType type) {
        return as(fixture.scenario().shipper(),() -> engine.search(Long.parseLong(fixture.scenario().request()),type));
    }

    @Test void AC24_38_fullEngineReusesConstraintsScoresCompleteCohortAndNeverWrites() throws Exception {
        var f = fixture();
        var tripBefore = jdbc.queryForList("SELECT id,status,row_version,remaining_weight_kg,remaining_volume_m3 FROM backhaul_trips ORDER BY id");
        assertEquals(List.of(f.a(),f.b(),f.d()),search(f,StrategyType.DISTANCE).items().stream().map(r -> Long.toString(r.tripId())).toList());
        assertEquals(List.of(f.b(),f.d(),f.a()),search(f,StrategyType.COST).items().stream().map(r -> Long.toString(r.tripId())).toList());
        var balanced = search(f,null);
        assertEquals(List.of(f.b(),f.a(),f.d()),balanced.items().stream().map(r -> Long.toString(r.tripId())).toList());
        assertEquals(List.of("61.20","60.30","29.33"),balanced.items().stream().map(r -> r.displayScore().toPlainString()).toList());
        assertEquals(4,balanced.evaluatedCount());assertEquals(3,balanced.eligibleCount());
        assertEquals(0,balanced.routingUnavailableCount());assertFalse(balanced.partial());
        assertEquals(List.of("FIXTURE"),balanced.sourceKinds());
        assertTrue(balanced.items().stream().allMatch(r -> r.explanations().size()==3));
        assertEquals(tripBefore,jdbc.queryForList("SELECT id,status,row_version,remaining_weight_kg,remaining_volume_m3 FROM backhaul_trips ORDER BY id"));
        assertEquals("OPEN",state("shipment_requests",f.scenario().request()));
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));
    }

    @Test void AC36_42_partialUnavailableAllUnavailableAndHardFailureAreDistinct() throws Exception {
        var f = fixture();
        var fixtureRouting = routing.delegate;
        routing.delegate = (a,b,c,d) -> {
            if (a.latitude().compareTo(new BigDecimal("18.7"))==0) throw new DomainFailure("ROUTING_UNAVAILABLE","Controlled provider timeout");
            return fixtureRouting.compare(a,b,c,d);
        };
        var partial = search(f,StrategyType.BALANCED);
        assertEquals(2,partial.items().size());assertEquals(1,partial.routingUnavailableCount());
        assertTrue(partial.partial());assertEquals(List.of("ROUTING_UNAVAILABLE_FOR_SOME_CANDIDATES"),partial.warnings());
        routing.delegate = (a,b,c,d) -> {throw new DomainFailure("ROUTING_UNAVAILABLE","Controlled all-provider failure");};
        assertEquals("ROUTING_UNAVAILABLE",assertThrows(DomainFailure.class,() -> search(f,StrategyType.BALANCED)).code());
        routing.delegate = (a,b,c,d) -> new RouteMetrics(new RouteSource(RouteSource.Kind.FIXTURE,"test","synthetic",null,"detour-ineligible"),Checks.now(clock),
                new BigDecimal("600"),new BigDecimal("660"),new BigDecimal("3600"),List.of(new BigDecimal("900"),new BigDecimal("1800"),new BigDecimal("900")),null,null);
        var empty = search(f,StrategyType.DISTANCE);
        assertTrue(empty.items().isEmpty());assertEquals(0,empty.routingUnavailableCount());assertFalse(empty.partial());
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));
    }

    @Test void AC28_30_timeAndBudgetFailuresNeverReachScoring() throws Exception {
        var s = scenario();
        routing.rerouted = new BigDecimal("641");
        var overBudget = as(s.shipper(),() -> engine.search(Long.parseLong(s.request()),StrategyType.COST));
        assertTrue(overBudget.items().isEmpty());assertFalse(overBudget.partial());
        routing.delegate = (a,b,c,d) -> new RouteMetrics(new RouteSource(RouteSource.Kind.FIXTURE,"test","synthetic",null,"late-delivery"),Checks.now(clock),
                new BigDecimal("600"),new BigDecimal("605"),new BigDecimal("3600"),List.of(BigDecimal.ZERO,new BigDecimal("100000"),BigDecimal.ZERO),null,null);
        assertTrue(as(s.shipper(),() -> engine.search(Long.parseLong(s.request()),StrategyType.BALANCED)).items().isEmpty());
    }

    @Test void candidatesChangedWhileRoutingAreDiscardedAndExactComparisonConflicts() throws Exception {
        var s = scenario();
        routing.beforeReturn.set(() -> writes.execute(() -> {jdbc.update("UPDATE backhaul_trips SET content_revision=content_revision+1,row_version=row_version+1 WHERE id=?",s.trip());return null;}));
        var result = as(s.shipper(),() -> engine.search(Long.parseLong(s.request()),StrategyType.BALANCED));
        assertTrue(result.items().isEmpty());assertEquals(List.of("CANDIDATES_CHANGED_DURING_EVALUATION"),result.warnings());
        assertEquals("INVALID_STATE",assertThrows(DomainFailure.class,() -> as(s.shipper(),() -> engine.compare(Long.parseLong(s.request()),Long.parseLong(s.trip()),StrategyType.DISTANCE))).code());
        routing.beforeReturn.set(() -> {});
        var exact = as(s.shipper(),() -> engine.compare(Long.parseLong(s.request()),Long.parseLong(s.trip()),null));
        assertEquals(Long.parseLong(s.trip()),exact.tripId());
        assertEquals("INVALID_STATE",assertThrows(DomainFailure.class,() -> as(s.shipper(),() -> engine.compare(Long.parseLong(s.request()),Long.MAX_VALUE,null))).code());
    }

    @Test void DT12_concurrentDatabaseBackedSearchesDoNotShareStrategySelection() throws Exception {
        var f = fixture();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var tasks = new ArrayList<Future<?>>();
            for (int i=0;i<9;i++) {
                StrategyType type = StrategyType.values()[i%3];
                tasks.add(executor.submit(() -> assertEquals(type==StrategyType.DISTANCE?f.a():f.b(),Long.toString(search(f,type).items().getFirst().tripId()))));
            }
            for (var task:tasks) task.get(15,TimeUnit.SECONDS);
        }
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));
    }
}
