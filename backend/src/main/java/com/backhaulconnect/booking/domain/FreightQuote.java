package com.backhaulconnect.booking.domain;
import com.backhaulconnect.booking.domain.validation.RouteEvidence;
import com.backhaulconnect.trip.domain.PricePolicy;
import com.backhaulconnect.shared.domain.*;
import java.math.BigDecimal;
import java.time.Instant;
public record FreightQuote(BigDecimal amountThb,Instant quotedAt,long tripRevision,long requestRevision,long vehicleRevision,PricePolicy price,RouteEvidence evidence) {
    public FreightQuote {
        if(quotedAt==null || quotedAt.getNano()%1000!=0 || tripRevision<0 || requestRevision<0 || vehicleRevision<0 || price==null || evidence==null)throw new IllegalArgumentException("Invalid freight quote");
        amountThb=Checks.decimal(amountThb==null?null:amountThb.toPlainString(),"quotedAmountThb",14,2,true);
        if(amountThb.compareTo(price.estimate(evidence.metrics().detourKm()))!=0)throw new IllegalArgumentException("Inconsistent freight quote");
    }
    public boolean matches(long trip,long request,long vehicle,BigDecimal amount,BigDecimal detour){return tripRevision==trip && requestRevision==request && vehicleRevision==vehicle && amountThb.compareTo(amount)==0 && evidence.metrics().detourKm().compareTo(detour)==0;}
}
