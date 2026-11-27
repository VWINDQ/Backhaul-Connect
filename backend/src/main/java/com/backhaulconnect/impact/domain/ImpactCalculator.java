package com.backhaulconnect.impact.domain;

import java.math.*;
import java.util.*;
import java.util.function.Function;

public final class ImpactCalculator {
    private static final MathContext MC = MathContext.DECIMAL128;
    public record Metrics(BigDecimal weightUtilization, BigDecimal volumeUtilization, BigDecimal reservedWeightShare,
                          BigDecimal reservedVolumeShare, BigDecimal estimatedCostSavingsThb, BigDecimal estimatedCo2AvoidedKg) {}
    public record SourceGroup(String sourceKind, long completedShipments, long benefitedShippers, Metrics metrics,
                              Map<String,Long> covered, Map<String,Long> missing) {}
    public record Summary(long completedShipments, Long successfulMatches, Long matchingCohortSize, BigDecimal matchingSuccessRate,
                          long benefitedShippers, Metrics metrics, List<SourceGroup> groups, List<String> sourceKinds,
                          Map<String,Long> covered, Map<String,Long> missing, List<ImpactBaseline> provenance) {}

    private BigDecimal percent(BigDecimal part, BigDecimal maximum) {
        return part.divide(maximum, MC).multiply(new BigDecimal("100"), MC);
    }
    private BigDecimal weight(ImpactSample sample) {
        var trip = sample.input().trip();var load = trip.originalLoad().weightKg();
        return load == null ? null : percent(load.add(sample.input().request().cargo().capacity().weightKg()), trip.vehicleMaximum().weightKg());
    }
    private BigDecimal volume(ImpactSample sample) {
        var trip = sample.input().trip();var load = trip.originalLoad().volumeM3();
        return load == null ? null : percent(load.add(sample.input().request().cargo().capacity().volumeM3()), trip.vehicleMaximum().volumeM3());
    }
    private BigDecimal savings(ImpactSample sample) {
        var baseline = sample.baseline();
        return baseline == null || baseline.referenceCostThb() == null ? null : baseline.referenceCostThb().subtract(sample.paidAmountThb());
    }
    private BigDecimal emissions(ImpactSample sample) {
        var b = sample.baseline();
        if (b == null || !b.completeEmissions()) return null;
        var route = sample.acceptedMetrics();
        // DD-07: actual accepted new distance, including new < original. Never original + clamped detour.
        return route.originalDistanceKm().multiply(b.originalFactor(), MC)
                .add(b.avoidedSeparateDistanceKm().multiply(b.separateFactor(), MC), MC)
                .subtract(route.newDistanceKm().multiply(b.loadedFactor(), MC), MC);
    }
    private record Aggregate(BigDecimal value, long count) {}
    private Aggregate aggregate(List<ImpactSample> samples, Function<ImpactSample,BigDecimal> metric, boolean average) {
        var values = samples.stream().map(metric).filter(Objects::nonNull).toList();
        if (values.isEmpty()) return new Aggregate(null, 0);
        var sum = values.stream().reduce(BigDecimal.ZERO, (a,b) -> a.add(b, MC));
        return new Aggregate(average ? sum.divide(BigDecimal.valueOf(values.size()), MC) : sum, values.size());
    }
    private SourceGroup group(String kind, List<ImpactSample> samples) {
        var weight = aggregate(samples,this::weight,true);var volume = aggregate(samples,this::volume,true);
        var reservedWeight = aggregate(samples,s -> percent(s.input().request().cargo().capacity().weightKg(),s.input().trip().advertised().weightKg()),true);
        var reservedVolume = aggregate(samples,s -> percent(s.input().request().cargo().capacity().volumeM3(),s.input().trip().advertised().volumeM3()),true);
        var cost = aggregate(samples,this::savings,false);var co2 = aggregate(samples,this::emissions,false);
        var counts = new LinkedHashMap<String,Long>();
        counts.put("weightUtilization",weight.count());counts.put("volumeUtilization",volume.count());
        counts.put("reservedWeightShare",reservedWeight.count());counts.put("reservedVolumeShare",reservedVolume.count());
        counts.put("estimatedCostSavingsThb",cost.count());counts.put("estimatedCo2AvoidedKg",co2.count());
        var missing = new LinkedHashMap<String,Long>();counts.forEach((name,count) -> missing.put(name,samples.size()-count));
        return new SourceGroup(kind,samples.size(),samples.stream().map(ImpactSample::shipperId).distinct().count(),
                new Metrics(weight.value(),volume.value(),reservedWeight.value(),reservedVolume.value(),cost.value(),co2.value()),Map.copyOf(counts),Map.copyOf(missing));
    }
    public Summary summarize(ImpactRepository.Snapshot snapshot) {
        var samples = snapshot.completed();
        if (samples.stream().map(ImpactSample::tripId).distinct().count() != samples.size())
            throw new IllegalStateException("One completed booking per trip required");
        var bySource = new TreeMap<String,List<ImpactSample>>();
        samples.forEach(s -> bySource.computeIfAbsent(s.acceptedMetrics().source().kind().name(),ignored -> new ArrayList<>()).add(s));
        var groups = bySource.entrySet().stream().map(e -> group(e.getKey(),e.getValue())).toList();
        var all = group("ALL",samples);
        var sourceKinds = new TreeSet<>(bySource.keySet());sourceKinds.addAll(snapshot.cohortSuccessesBySource().keySet());
        boolean mixed = sourceKinds.size() > 1;
        var rate = snapshot.matchingCohortSize() == null || snapshot.matchingCohortSize() == 0 || mixed ? null
                : percent(BigDecimal.valueOf(snapshot.successfulMatches()),BigDecimal.valueOf(snapshot.matchingCohortSize()));
        var metrics = mixed ? new Metrics(null,null,null,null,null,null) : all.metrics();
        return new Summary(samples.size(),snapshot.successfulMatches(),snapshot.matchingCohortSize(),rate,
                all.benefitedShippers(),metrics,groups,List.copyOf(sourceKinds),all.covered(),all.missing(),
                samples.stream().map(ImpactSample::baseline).filter(Objects::nonNull).distinct().toList());
    }
}
