package com.backhaulconnect.shared.web;

import com.backhaulconnect.shared.domain.Location;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Public operational projections must not reveal counterparty endpoints or labels. */
public final class LocationPrivacy {
    private LocationPrivacy() {}
    public record GridCell(String south, String west, String north, String east) {}
    public record GeneralizedLocation(String precision, String label, GridCell gridCell) {}

    public static GeneralizedLocation generalized(Location location) {
        var south = location.latitude().setScale(1, RoundingMode.FLOOR);
        var west = location.longitude().setScale(1, RoundingMode.FLOOR);
        var step = new BigDecimal("0.1");
        return new GeneralizedLocation("APPROXIMATE", "Approximate area", new GridCell(south.toPlainString(),
                west.toPlainString(), south.add(step).min(new BigDecimal("90")).toPlainString(),
                west.add(step).min(new BigDecimal("180")).toPlainString()));
    }
}
