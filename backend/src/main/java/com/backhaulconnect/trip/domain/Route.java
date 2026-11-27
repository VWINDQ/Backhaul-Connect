package com.backhaulconnect.trip.domain;
import com.backhaulconnect.shared.domain.*;
public record Route(Location origin,Location destination) {
    public Route {if(origin==null || destination==null || origin.samePoint(destination)) throw DomainFailure.invalid("destination","Trip endpoints must differ");}
}
