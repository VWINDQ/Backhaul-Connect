package com.backhaulconnect.impact.domain;

import com.backhaulconnect.booking.domain.BookingInputSnapshot;
import com.backhaulconnect.booking.domain.validation.RouteMetrics;
import java.math.BigDecimal;

/** Completed immutable trip/input and accepted-route snapshots only. */
public record ImpactSample(long tripId, long shipperId, BookingInputSnapshot input, RouteMetrics acceptedMetrics,
                           BigDecimal paidAmountThb, ImpactBaseline baseline) {}
