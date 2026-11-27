package com.backhaulconnect.trip.domain;
import com.backhaulconnect.shared.domain.DomainFailure;
import java.math.BigDecimal;
public record OriginalLoad(BigDecimal weightKg,BigDecimal volumeM3) {
    public OriginalLoad {validate(weightKg);validate(volumeM3);if(weightKg!=null)weightKg=weightKg.setScale(3);if(volumeM3!=null)volumeM3=volumeM3.setScale(3);}
    private static void validate(BigDecimal value) {if(value!=null && (value.signum()<0 || value.scale()>3 || value.setScale(3).precision()>12)) throw DomainFailure.invalid("originalLoad","Invalid known original load");}
}
