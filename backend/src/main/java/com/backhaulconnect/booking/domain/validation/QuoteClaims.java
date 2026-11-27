package com.backhaulconnect.booking.domain.validation;
import com.backhaulconnect.shared.domain.*;
import java.math.BigDecimal;
import java.time.Instant;
public record QuoteClaims(long actorId,long requestId,long tripId,long tripRevision,long requestRevision,long vehicleRevision,BigDecimal amountThb,BigDecimal detourKm,Instant issuedAt,Instant expiresAt,String nonce) {
    public QuoteClaims {
        if(actorId<=0 || requestId<=0 || tripId<=0 || tripRevision<0 || requestRevision<0 || vehicleRevision<0 || issuedAt==null || expiresAt==null || issuedAt.getNano()%1000!=0 || expiresAt.getNano()%1000!=0 || !issuedAt.plusSeconds(600).equals(expiresAt))throw new DomainFailure("STALE_QUOTE","Invalid quote");
        amountThb=Checks.decimal(amountThb==null?null:amountThb.toPlainString(),"amountThb",14,2,true);detourKm=Checks.decimal(detourKm==null?null:detourKm.toPlainString(),"detourKm",12,3,true);nonce=Checks.text(nonce,"nonce",100);
    }
    public void requireFor(long actor,long request,long trip,Instant now){if(actor!=actorId || request!=requestId || trip!=tripId || now.isBefore(issuedAt) || !now.isBefore(expiresAt))throw new DomainFailure("STALE_QUOTE","Invalid or expired quote");}
    public boolean matches(long tripRev,long requestRev,long vehicleRev,BigDecimal amount,BigDecimal detour){return tripRevision==tripRev && requestRevision==requestRev && vehicleRevision==vehicleRev && amountThb.compareTo(amount)==0 && detourKm.compareTo(detour)==0;}
}
