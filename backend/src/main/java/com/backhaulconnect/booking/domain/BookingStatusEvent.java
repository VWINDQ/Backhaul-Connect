package com.backhaulconnect.booking.domain;
import java.time.Instant;
public record BookingStatusEvent(Long id,BookingStatus previousStatus,BookingStatus nextStatus,ActorRef actor,Instant occurredAt,BookingReason reasonCode) {
    public BookingStatusEvent {if(nextStatus==null || actor==null || occurredAt==null || occurredAt.getNano()%1000!=0 || (previousStatus==null && nextStatus!=BookingStatus.PENDING) || (reasonCode!=null && reasonCode.systemOnly()!=(actor.kind()==ActorRef.Kind.SYSTEM)))throw new IllegalArgumentException("Invalid booking event");}
}
