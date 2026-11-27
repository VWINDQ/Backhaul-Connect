package com.backhaulconnect.shared.domain;
import java.math.BigDecimal;
public record Location(String label,BigDecimal latitude,BigDecimal longitude) {
    public Location {
        label=Checks.text(label,"location.label",255);
        latitude=coordinate(latitude,"latitude",90);longitude=coordinate(longitude,"longitude",180);
    }
    private static BigDecimal coordinate(BigDecimal value,String field,int limit) {
        if(value==null || value.scale()>6 || value.abs().compareTo(BigDecimal.valueOf(limit))>0)
            throw DomainFailure.invalid(field,"Coordinate range or precision invalid");
        return value.setScale(6);
    }
    public boolean samePoint(Location other) {return latitude.compareTo(other.latitude)==0 && longitude.compareTo(other.longitude)==0;}
}
