package com.backhaulconnect.booking.domain;
public enum BookingReason {CARRIER_REJECTED,SHIPPER_CANCELLED,CARRIER_CANCELLED,PLAN_CHANGED,STALE_QUOTE,TRIP_RESERVED,EXPIRED;
    public boolean systemOnly(){return this==STALE_QUOTE || this==TRIP_RESERVED || this==EXPIRED;}
}
