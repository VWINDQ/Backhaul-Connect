package com.backhaulconnect.booking.domain.validation;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.vehicle.domain.Vehicle;
import com.backhaulconnect.trip.domain.BackhaulTrip;
import com.backhaulconnect.shipment.domain.*;
import java.math.BigDecimal;
import java.time.Instant;
public final class EligibilityPolicy {
    private final TimeWindowEvaluator time=new TimeWindowEvaluator();private final CostCalculator cost=new CostCalculator();
    public void basic(BackhaulTrip trip,ShipmentRequest request,Vehicle vehicle,User carrier,User shipper,Instant now,boolean pending){
        if(carrier.id()!=vehicle.ownerId() || shipper.id()!=request.shipperId() || vehicle.id()==null || vehicle.id()!=trip.vehicleId())throw new DomainFailure("INVALID_STATE","Inconsistent booking parties");
        carrier.requirePermission(Permission.MANAGE_TRIPS);shipper.requirePermission(Permission.MANAGE_REQUESTS);
        if(!vehicle.active() || !trip.isOpenAt(now) || request.plan().window().expired(now) || request.status()!=(pending?RequestStatus.PENDING_BOOKING:RequestStatus.OPEN))throw new DomainFailure("INVALID_STATE","Trip, vehicle or request is unavailable");
        if(!vehicle.supports(request.plan().cargo().category()) || !trip.remaining().contains(request.plan().cargo().capacity()))throw new DomainFailure("INVALID_STATE","Cargo is incompatible or exceeds capacity");
    }
    public RouteEvidence evaluate(BackhaulTrip trip,ShipmentRequest request,RouteMetrics metrics,Instant now){
        var max=trip.plan().maxDetourKm().min(request.plan().maxDetourKm());if(metrics.detourKm().compareTo(max)>0)throw new DomainFailure("INVALID_STATE","Detour exceeds limit");
        if(amount(trip,metrics).compareTo(request.plan().budgetThb())>0)throw new DomainFailure("INVALID_STATE","Quote exceeds budget");
        return new RouteEvidence(metrics,time.evaluate(trip,request,metrics),now);
    }
    public BigDecimal amount(BackhaulTrip trip,RouteMetrics metrics){return cost.estimate(trip.plan().price(),metrics);}
}
