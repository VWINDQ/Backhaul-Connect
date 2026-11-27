package com.backhaulconnect.shared.web;

import com.backhaulconnect.shared.domain.*;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.Locale;

public final class Views {
    private Views() {}
    private static final DateTimeFormatter INSTANT=new DateTimeFormatterBuilder().appendInstant(6).toFormatter(Locale.ROOT);
    public static String instant(Instant value) {return value==null?null:INSTANT.format(value);}
    public record CapacityView(String weightKg,String volumeM3) {}
    public record LocationView(String label,String latitude,String longitude) {}
    public static CapacityView capacity(Capacity value) {return new CapacityView(value.weightKg().toPlainString(),value.volumeM3().toPlainString());}
    public static LocationView location(Location value) {return new LocationView(value.label(),value.latitude().toPlainString(),value.longitude().toPlainString());}
}
