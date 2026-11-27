package com.backhaulconnect.booking.domain;
import com.backhaulconnect.trip.domain.TripPlan;
import com.backhaulconnect.shipment.domain.ShipmentPlan;
import com.backhaulconnect.vehicle.domain.VehicleType;
public record BookingInputSnapshot(long carrierId,long shipperId,VehicleType vehicleType,TripPlan trip,ShipmentPlan request) {
    public BookingInputSnapshot {if(carrierId<=0 || shipperId<=0 || vehicleType==null || trip==null || request==null)throw new IllegalArgumentException("Invalid booking input snapshot");}
}
