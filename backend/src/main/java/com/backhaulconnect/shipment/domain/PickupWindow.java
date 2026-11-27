package com.backhaulconnect.shipment.domain;
import com.backhaulconnect.shared.domain.DomainFailure;
import java.time.Instant;
public record PickupWindow(Instant earliestPickupAt,Instant latestPickupAt,Instant deliveryDeadlineAt) {
    public PickupWindow {if(earliestPickupAt==null || latestPickupAt==null || deliveryDeadlineAt==null || earliestPickupAt.isAfter(latestPickupAt) || !latestPickupAt.isBefore(deliveryDeadlineAt)) throw DomainFailure.invalid("latestPickupAt","Require earliest <= latest < delivery deadline");}
    public boolean expired(Instant now) {return now.isAfter(latestPickupAt);}
}
