package com.backhaulconnect.shared.domain;
import java.math.BigDecimal;
public record Capacity(BigDecimal weightKg,BigDecimal volumeM3) {
    public Capacity {
        if(weightKg==null || volumeM3==null || weightKg.signum()<0 || volumeM3.signum()<0 || weightKg.scale()>3 || volumeM3.scale()>3)
            throw DomainFailure.invalid("capacity","Capacity must be nonnegative with at most 3 decimal places");
        weightKg=weightKg.setScale(3);volumeM3=volumeM3.setScale(3);
        if(weightKg.precision()>12 || volumeM3.precision()>12) throw DomainFailure.invalid("capacity","Capacity exceeds storage range");
    }
    public void requirePositive() {if(weightKg.signum()==0 || volumeM3.signum()==0) throw DomainFailure.invalid("capacity","Weight and volume must be positive");}
    public boolean contains(Capacity other) {return weightKg.compareTo(other.weightKg)>=0 && volumeM3.compareTo(other.volumeM3)>=0;}
    public Capacity plus(Capacity other) {return new Capacity(weightKg.add(other.weightKg),volumeM3.add(other.volumeM3));}
    public Capacity minus(Capacity other) {
        if(!contains(other)) throw new DomainFailure("BOOKING_CONFLICT","Capacity is no longer available");
        return new Capacity(weightKg.subtract(other.weightKg),volumeM3.subtract(other.volumeM3));
    }
}
