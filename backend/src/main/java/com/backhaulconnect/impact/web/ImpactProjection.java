package com.backhaulconnect.impact.web;

import com.backhaulconnect.impact.application.ImpactService;
import com.backhaulconnect.impact.domain.*;
import com.backhaulconnect.shared.web.Views;
import java.math.*;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public final class ImpactProjection {
    public record Metrics(String weightUtilization,String volumeUtilization,String reservedWeightShare,String reservedVolumeShare,
                          String estimatedCostSavingsThb,String estimatedCo2AvoidedKg) {}
    public record SourceGroup(String sourceKind,long completedShipments,long benefitedShippers,Metrics metrics,
                              Map<String,Long> covered,Map<String,Long> missing) {}
    public record Provenance(String sourceKind,String referenceCostThb,String avoidedSeparateDistanceKm,String originalFactor,
                             String separateFactor,String loadedFactor,String costSource,String emissionSource,String assumptions) {}
    public record Coverage(String scope,String aggregation,Map<String,String> units,Map<String,Long> covered,Map<String,Long> missing,
                           Map<String,Long> cohortSuccessesBySource,List<SourceGroup> bySource,List<Provenance> provenance,List<String> reasons) {}
    public record ImpactView(String from,String to,String asOf,long completedShipments,Long successfulMatches,Long matchingCohortSize,
                             String matchingSuccessRate,String weightUtilization,String volumeUtilization,String reservedWeightShare,
                             String reservedVolumeShare,String estimatedCostSavingsThb,String estimatedCo2AvoidedKg,long benefitedShippers,
                             Coverage metricCoverage,List<String> assumptions,List<String> sourceKinds) {}
    private String number(BigDecimal value,int scale) { return value==null ? null : value.setScale(scale,RoundingMode.HALF_UP).toPlainString(); }
    private Metrics metrics(ImpactCalculator.Metrics m) {
        return new Metrics(number(m.weightUtilization(),2),number(m.volumeUtilization(),2),number(m.reservedWeightShare(),2),
                number(m.reservedVolumeShare(),2),number(m.estimatedCostSavingsThb(),2),number(m.estimatedCo2AvoidedKg(),6));
    }
    public ImpactView view(ImpactService.Result result) {
        var s=result.summary();var m=metrics(s.metrics());var reasons=new ArrayList<String>();
        if(s.sourceKinds().size()>1)reasons.add("MIXED_ROUTE_SOURCES_USE_SEPARATE_GROUPS");
        if(s.matchingCohortSize()==null)reasons.add("CARRIER_HAS_NO_REQUEST_COHORT");
        else if(s.matchingCohortSize()==0)reasons.add("EMPTY_MATCHING_COHORT");
        if(s.missing().get("weightUtilization")>0 || s.missing().get("volumeUtilization")>0)reasons.add("ORIGINAL_LOAD_UNKNOWN_FOR_SOME_COMPLETED_TRIPS");
        if(s.missing().get("estimatedCostSavingsThb")>0 || s.missing().get("estimatedCo2AvoidedKg")>0)reasons.add("BASELINE_OR_FACTORS_MISSING_FOR_SOME_COMPLETED_TRIPS");
        var groups=s.groups().stream().map(g -> new SourceGroup(g.sourceKind(),g.completedShipments(),g.benefitedShippers(),metrics(g.metrics()),g.covered(),g.missing())).toList();
        var provenance=s.provenance().stream().map(b -> new Provenance(b.sourceKind(),number(b.referenceCostThb(),2),number(b.avoidedSeparateDistanceKm(),3),
                number(b.originalFactor(),6),number(b.separateFactor(),6),number(b.loadedFactor(),6),b.costSource(),b.emissionSource(),b.assumptions())).toList();
        var coverage=new Coverage(result.scope().name(),"Utilization/share: mean per completed trip; savings/emissions: sum over covered completed bookings only",
                Map.of("ratesAndShares","percent","cost","THB estimate","emissions","kg CO2 estimate","distance","km","factors","kg CO2/km"),
                s.covered(),s.missing(),result.snapshot().cohortSuccessesBySource(),groups,provenance,List.copyOf(reasons));
        var assumptions=List.of("ESTIMATES, not measured savings or experimental results. No default reference costs or emissions factors.",
                "Completed deliveredAt in [from,to); current-snapshot request cohort by latestPickupAt in [from,to) and <=asOf. No historical reconstruction.",
                "Full utilization=(known original load+cargo)/snapshotted vehicle maximum; reserved share=cargo/advertised capacity. Missing components stay null.",
                "CO2 avoided=originalDistance*originalFactor+avoidedSeparateDistance*separateFactor-acceptedActualNewDistance*loadedFactor; negatives preserved.",
                "LIVE and FIXTURE route evidence separated; mixed source top-level estimates/rate unavailable. SYNTHETIC baseline provenance remains explicit.");
        return new ImpactView(Views.instant(result.from()),Views.instant(result.to()),Views.instant(result.asOf()),s.completedShipments(),s.successfulMatches(),s.matchingCohortSize(),
                number(s.matchingSuccessRate(),2),m.weightUtilization(),m.volumeUtilization(),m.reservedWeightShare(),m.reservedVolumeShare(),
                m.estimatedCostSavingsThb(),m.estimatedCo2AvoidedKg(),s.benefitedShippers(),coverage,assumptions,s.sourceKinds());
    }
}
