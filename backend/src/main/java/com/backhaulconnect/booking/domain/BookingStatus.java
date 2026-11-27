package com.backhaulconnect.booking.domain;
public enum BookingStatus {PENDING,ACCEPTED,REJECTED,PICKED_UP,IN_TRANSIT,DELIVERED,CANCELLED;
    public boolean operational(){return this==ACCEPTED || this==PICKED_UP || this==IN_TRANSIT;}
}
