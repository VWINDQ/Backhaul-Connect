package com.backhaulconnect.shipment.domain;
import com.backhaulconnect.shared.domain.*;
import java.math.BigDecimal;
public record ShipmentPlan(Cargo cargo,Location pickup,Location dropoff,PickupWindow window,BigDecimal budgetThb,BigDecimal maxDetourKm) {
    public ShipmentPlan {
        if(cargo==null || pickup==null || dropoff==null || window==null) throw DomainFailure.invalid("request","Request data required");
        if(pickup.samePoint(dropoff)) throw DomainFailure.invalid("dropoff","Pickup and dropoff must differ");
        if(budgetThb==null || budgetThb.signum()<=0 || budgetThb.scale()>2 || budgetThb.setScale(2).precision()>14) throw DomainFailure.invalid("budgetThb","Positive canonical budget required");
        if(maxDetourKm==null || maxDetourKm.signum()<=0 || maxDetourKm.scale()>3 || maxDetourKm.setScale(3).precision()>12) throw DomainFailure.invalid("maxDetourKm","Positive canonical detour required");
        budgetThb=budgetThb.setScale(2);maxDetourKm=maxDetourKm.setScale(3);
    }
}
