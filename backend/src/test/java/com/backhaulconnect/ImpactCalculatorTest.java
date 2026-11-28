package com.backhaulconnect;

import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.impact.domain.*;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.vehicle.domain.VehicleType;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ImpactCalculatorTest extends CoreDomainFixtures {
    ImpactSample sample(long id,RouteSource.Kind kind,ImpactBaseline baseline,boolean known) {
        var p=plan();
        var trip=new TripPlan(p.route(),p.schedule(),p.advertised(),p.maxDetourKm(),p.price(),new OriginalLoad(known?n("400"):null,known?n("1"):null),p.vehicleMaximum());
        var source=new RouteSource(kind,"unit","synthetic",null,kind==RouteSource.Kind.FIXTURE?"impact-unit":null);
        var route=new RouteMetrics(source,NOW,n("600"),n("500"),n("3600"),List.of(n("900"),n("1800"),n("900")),null,null);
        return new ImpactSample(id,2,new BookingInputSnapshot(1,2,VehicleType.TRUCK,trip,requestPlan()),route,n("1800"),baseline);
    }
    ImpactBaseline baseline(String cost) {
        return new ImpactBaseline(cost==null?null:n(cost),n("10"),n("0.5"),n("0.1"),n("1"),
                cost==null?null:"Synthetic test cost","Synthetic test factors","Not measured; correctness fixture only","SYNTHETIC");
    }
    @Test void AC65_66_68_73_74_completedAveragesAndDefinedCohortAreExact() {
        var samples=new ArrayList<ImpactSample>();for(int i=1;i<=6;i++)samples.add(sample(i,RouteSource.Kind.FIXTURE,baseline("3500"),true));
        var s=new ImpactCalculator().summarize(new ImpactRepository.Snapshot(samples,30L,24L,Map.of("FIXTURE",24L)));
        assertEquals(6,s.completedShipments());assertEquals(0,n("80").compareTo(s.matchingSuccessRate()));
        assertEquals(0,n("70").compareTo(s.metrics().weightUtilization()));
        assertEquals(0,n("10200").compareTo(s.metrics().estimatedCostSavingsThb()));
        assertEquals(0,n("-1194").compareTo(s.metrics().estimatedCo2AvoidedKg()));
        assertEquals(1,s.benefitedShippers());assertEquals(6,s.covered().get("estimatedCo2AvoidedKg"));
        assertEquals(1,s.provenance().size());
    }
    @Test void AC67_mixedSourcesMissingInputsAndPartialCoverageRemainExplicit() {
        var a=sample(1,RouteSource.Kind.FIXTURE,null,false);var b=sample(2,RouteSource.Kind.LIVE,baseline("1700"),true);
        var s=new ImpactCalculator().summarize(new ImpactRepository.Snapshot(List.of(a,b),2L,2L,Map.of("LIVE",1L,"FIXTURE",1L)));
        assertNull(s.matchingSuccessRate());assertNull(s.metrics().estimatedCostSavingsThb());assertNull(s.metrics().reservedWeightShare());
        assertEquals(List.of("FIXTURE","LIVE"),s.sourceKinds());assertEquals(2,s.groups().size());
        assertNull(s.groups().get(0).metrics().estimatedCo2AvoidedKg());
        assertEquals(0,n("-100").compareTo(s.groups().get(1).metrics().estimatedCostSavingsThb()));
        assertEquals(1,s.missing().get("weightUtilization"));
        var empty=new ImpactCalculator().summarize(new ImpactRepository.Snapshot(List.of(),0L,0L,Map.of()));
        assertNull(empty.matchingSuccessRate());assertNull(empty.metrics().estimatedCo2AvoidedKg());
        assertThrows(IllegalStateException.class,()->new ImpactCalculator().summarize(new ImpactRepository.Snapshot(List.of(a,a),null,null,Map.of())));
    }
    @Test void BR50_51_baselineProvenanceAndOptionalFactorsAreValidated() {
        assertThrows(IllegalArgumentException.class,()->baseline("-1"));
        assertThrows(IllegalArgumentException.class,()->new ImpactBaseline(n("10"),null,null,null,null,null,null,"fixture","SYNTHETIC"));
        assertThrows(IllegalArgumentException.class,()->new ImpactBaseline(null,n("10"),n("0"),null,null,null,"source","fixture","SYNTHETIC"));
        var partial=new ImpactBaseline(null,n("10"),n("0.5"),null,n("1"),null,"Synthetic fixture","fixture only","SYNTHETIC");
        assertFalse(partial.completeEmissions());
        var sample=sample(1,RouteSource.Kind.FIXTURE,partial,true);
        var s=new ImpactCalculator().summarize(new ImpactRepository.Snapshot(List.of(sample),null,null,Map.of()));
        assertNull(s.metrics().estimatedCo2AvoidedKg());assertNull(s.metrics().estimatedCostSavingsThb());
    }
}
