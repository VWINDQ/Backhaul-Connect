package com.backhaulconnect.booking.domain.validation;
import com.backhaulconnect.shared.domain.DomainFailure;
import java.math.BigDecimal;
import java.util.List;
public record Geometry(List<List<BigDecimal>> coordinates) {
    public Geometry {
        if(coordinates==null || coordinates.size()<2 || coordinates.size()>100000) throw DomainFailure.invalid("geometry","Invalid LineString");
        coordinates=coordinates.stream().map(point->{
            if(point==null || point.size()!=2 || point.get(0)==null || point.get(1)==null || point.get(0).abs().compareTo(new BigDecimal("180"))>0 || point.get(1).abs().compareTo(new BigDecimal("90"))>0)throw DomainFailure.invalid("geometry","Invalid coordinate");
            return List.copyOf(point);
        }).toList();
    }
}
