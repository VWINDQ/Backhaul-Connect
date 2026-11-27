package com.backhaulconnect.booking.domain.validation;
import java.time.Instant;
public record RouteEtas(Instant pickupStartAt,Instant pickupCompleteAt,Instant dropoffArrivalAt,Instant deliveryCompleteAt,Instant tripArrivalAt) {}
