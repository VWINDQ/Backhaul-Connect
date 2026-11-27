package com.backhaulconnect.trip.domain;
import com.backhaulconnect.shared.domain.*;
import java.math.BigDecimal;
public record TripPlan(Route route,TimeRange schedule,Capacity advertised,BigDecimal maxDetourKm,PricePolicy price,OriginalLoad originalLoad,Capacity vehicleMaximum) {
    public TripPlan {
        if(route==null || schedule==null || advertised==null || price==null || vehicleMaximum==null) throw DomainFailure.invalid("trip","Trip data required");
        advertised.requirePositive();vehicleMaximum.requirePositive();
        if(!vehicleMaximum.contains(advertised)) throw DomainFailure.invalid("advertisedCapacity","Exceeds vehicle maximum");
        if(maxDetourKm==null || maxDetourKm.signum()<=0 || maxDetourKm.scale()>3 || maxDetourKm.setScale(3).precision()>12) throw DomainFailure.invalid("maxDetourKm","Positive canonical detour required");
        maxDetourKm=maxDetourKm.setScale(3);if(originalLoad==null) originalLoad=new OriginalLoad(null,null);
        if((originalLoad.weightKg()!=null && advertised.weightKg().add(originalLoad.weightKg()).compareTo(vehicleMaximum.weightKg())>0)
            || (originalLoad.volumeM3()!=null && advertised.volumeM3().add(originalLoad.volumeM3()).compareTo(vehicleMaximum.volumeM3())>0))
            throw DomainFailure.invalid("advertisedCapacity","Exceeds space available with known original load");
    }
}
