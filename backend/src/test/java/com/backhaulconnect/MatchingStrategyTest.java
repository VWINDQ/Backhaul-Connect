package com.backhaulconnect;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.booking.domain.FreightQuote;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.matching.domain.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.vehicle.domain.*;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MatchingStrategyTest extends CoreDomainFixtures {
    final StrategyCatalog catalog = new StrategyCatalog(List.of(new DistanceMatchingStrategy(),
            new CostMatchingStrategy(), new BalancedMatchingStrategy()));

    MatchMetrics metrics(String detour,String shared,String cost,String weight,String volume) {
        return new MatchMetrics(n(detour),n(shared),n("50"),n(cost),n("2500"),cap("300","1.2"),cap(weight,volume));
    }

    MatchResult result(long id, MatchMetrics metrics, MatchingStrategy strategy) {
        var p = plan();
        var price = new PricePolicy(metrics.estimatedCostThb().setScale(2), n("0"));
        var tripPlan = new TripPlan(p.route(),p.schedule(),metrics.remaining(),metrics.sharedMaxDetourKm(),price,null,cap("1000","5"));
        var trip = new BackhaulTrip(id,id,tripPlan,metrics.remaining(),TripStatus.OPEN,0,0);
        var vehicle = new Vehicle(id,1,"SYNTHETIC-"+id,VehicleType.TRUCK,cap("1000","5"),Set.of(CargoCategory.GENERAL),true,0,0);
        var user = User.restore(1L,"Synthetic carrier","carrier@example.invalid","+66812345678","synthetic test hash",AccountStatus.ACTIVE,0,Role.CARRIER);
        var route = new RouteMetrics(new RouteSource(RouteSource.Kind.FIXTURE,"test","synthetic",null,"strategy-case"),NOW,
                n("600"),n("600").add(metrics.detourKm()),n("3600"),List.of(n("900"),n("1800"),n("900")),null,null);
        var evidence = new EligibilityPolicy().evaluate(trip,request(),route,NOW);
        var quote = new FreightQuote(metrics.estimatedCostThb().setScale(2),NOW,0,0,0,price,evidence);
        return new MatchResult(new MatchingCandidate(trip,vehicle,user),quote,metrics,strategy.type(),strategy.calculateScore(metrics),strategy.breakdown(metrics));
    }

    List<MatchResult> fixture(StrategyType type) {
        var strategy = catalog.resolve(type);
        return List.of(result(1,metrics("5","50","1800","600","2.4"),strategy),
                result(2,metrics("20","50","1200","375","1.5"),strategy),
                result(4,metrics("40","50","1500","900","4"),strategy)).stream().sorted(MatchResult.RANKING).toList();
    }

    @Test void AC31_34_approvedDistanceCostBalancedFixtureUsesPolymorphicCalculations() {
        assertEquals(List.of(1L,2L,4L), fixture(StrategyType.DISTANCE).stream().map(MatchResult::tripId).toList());
        assertEquals(List.of(2L,4L,1L), fixture(StrategyType.COST).stream().map(MatchResult::tripId).toList());
        var balanced = fixture(StrategyType.BALANCED);
        assertEquals(List.of(2L,1L,4L), balanced.stream().map(MatchResult::tripId).toList());
        assertEquals(List.of("61.20","60.30","29.33"), balanced.stream().map(r -> r.displayScore().toPlainString()).toList());
        assertEquals(0, balanced.getFirst().scoreBreakdown().weights().distance().compareTo(n("0.45")));
        assertTrue(balanced.stream().allMatch(r -> r.calculationScore().signum() >= 0 && r.calculationScore().compareTo(n("100")) <= 0));
        assertEquals(StrategyType.BALANCED, catalog.resolve(null).type());
    }

    @Test void DR07_distanceUsesCommonRequestDenominatorWhileBalancedUsesSharedMinimum() {
        var a = metrics("5","10","1800","600","2.4");
        var b = metrics("10","50","1800","600","2.4");
        var distance = catalog.resolve(StrategyType.DISTANCE);
        assertTrue(distance.calculateScore(a).compareTo(distance.calculateScore(b)) > 0);
        assertEquals(0,n("90").compareTo(distance.calculateScore(a)));
        assertEquals(n("50"),distance.breakdown(a).distanceDenominatorKm());
        var balanced = catalog.resolve(StrategyType.BALANCED);
        assertEquals(n("10"),balanced.breakdown(a).distanceDenominatorKm());
        assertTrue(balanced.calculateScore(a).compareTo(balanced.calculateScore(b)) < 0);
    }

    @Test void AC35_equalScoresUseDetourThenNumericTripIdAndNeverDisplayRounding() {
        var cost = catalog.resolve(StrategyType.COST);
        var common = metrics("5","50","1800","600","2.4");
        assertEquals(List.of(2L,10L),List.of(result(10,common,cost),result(2,common,cost)).stream().sorted(MatchResult.RANKING).map(MatchResult::tripId).toList());
        var detourLower = metrics("4","50","1800","600","2.4");
        assertEquals(10,List.of(result(2,common,cost),result(10,detourLower,cost)).stream().sorted(MatchResult.RANKING).toList().getFirst().tripId());
        var lowerPrice = metrics("5","50","1799.99","600","2.4");
        var rawHigher = result(10,lowerPrice,cost);var rawLower = result(2,common,cost);
        assertEquals(rawHigher.displayScore(),rawLower.displayScore());
        assertEquals(10,List.of(rawLower,rawHigher).stream().sorted(MatchResult.RANKING).toList().getFirst().tripId());
    }

    @Test void TC02_precisionRemainsDecimal128AndHardConstraintsPrecedeScoring() {
        assertEquals(MathContext.DECIMAL128,MatchMetrics.CALCULATION);
        var fractional = metrics("1","3","1","900","4");
        assertEquals(BigDecimal.ONE.subtract(n("1").divide(n("3"),MathContext.DECIMAL128),MathContext.DECIMAL128),fractional.distanceScore(n("3")));
        assertThrows(DomainFailure.class,() -> metrics("51","50","1800","600","2.4"));
        assertThrows(DomainFailure.class,() -> metrics("1","50","2500.01","600","2.4"));
        assertThrows(DomainFailure.class,() -> metrics("1","50","1800","299","2.4"));
        assertThrows(DomainFailure.class,() -> metrics("1","50","1800","600","1.199"));
        assertThrows(IllegalArgumentException.class,() -> fractional.distanceScore(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,() -> new StrategyWeights(n("-0.1"),n("1.1"),BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,() -> new StrategyWeights(n("0.4"),n("0.3"),n("0.2")));
        assertThrows(IllegalArgumentException.class,() -> new StrategyCatalog(List.of(new CostMatchingStrategy())));
        assertThrows(IllegalArgumentException.class,() -> new StrategyCatalog(List.of(new CostMatchingStrategy(),new CostMatchingStrategy())));
        var exact = new MatchMetrics(n("50"),n("50"),n("50"),n("2500"),n("2500"),cap("300","1.2"),cap("300","1.2"));
        assertEquals(0,exact.distanceScore(n("50")).compareTo(BigDecimal.ZERO));
        assertEquals(0,exact.costScore().compareTo(BigDecimal.ZERO));
        assertEquals(0,exact.capacityScore().compareTo(BigDecimal.ONE));
    }

    @Test void DT12_concurrentRequestsSelectIndependentStrategiesWithoutMutableSelector() throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var tasks = new ArrayList<Future<?>>();
            for (int i = 0; i < 30; i++) {
                StrategyType type = StrategyType.values()[i % StrategyType.values().length];
                tasks.add(executor.submit(() -> assertEquals(type == StrategyType.DISTANCE ? 1 : 2, fixture(type).getFirst().tripId())));
            }
            for (var task : tasks) task.get(5,TimeUnit.SECONDS);
        }
    }
}
