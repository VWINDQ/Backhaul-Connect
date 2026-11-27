package com.backhaulconnect.vehicle.domain;

import com.backhaulconnect.shared.domain.*;
import java.util.*;

public final class Vehicle {
    private final Long id;
    private final long ownerId,rowVersion;
    private String licensePlate;
    private VehicleType type;
    private Capacity maximum;
    private Set<CargoCategory> supported;
    private boolean active;
    private long contentRevision;
    public Vehicle(Long id,long ownerId,String plate,VehicleType type,Capacity maximum,Set<CargoCategory> supported,boolean active,long version,long revision) {
        if((id!=null && id<=0) || ownerId<=0 || version<0 || revision<0) throw new IllegalArgumentException("Invalid vehicle identity/version");
        this.id=id;this.ownerId=ownerId;this.rowVersion=version;this.active=active;this.contentRevision=revision;
        configure(plate,type,maximum,supported);
    }
    private void configure(String plate,VehicleType type,Capacity maximum,Set<CargoCategory> supported) {
        if(type==null || maximum==null || supported==null || supported.isEmpty() || supported.stream().anyMatch(Objects::isNull)) throw DomainFailure.invalid("vehicle","Vehicle type, capacity and cargo categories required");
        maximum.requirePositive();this.licensePlate=Checks.text(Checks.text(plate,"licensePlate",32).toUpperCase(Locale.ROOT),"licensePlate",32);
        this.type=type;this.maximum=maximum;this.supported=Set.copyOf(supported);
    }
    public void requireOwner(long actorId) {if(ownerId!=actorId) throw new DomainFailure("NOT_FOUND","Resource not found");}
    public void edit(String plate,VehicleType type,Capacity capacity,Set<CargoCategory> categories) {
        var oldPlate=licensePlate;var oldType=this.type;var oldMaximum=maximum;var oldSupported=supported;
        configure(plate,type,capacity,categories);
        if(!oldPlate.equals(licensePlate) || oldType!=this.type || !oldMaximum.equals(maximum) || !oldSupported.equals(supported)) contentRevision++;
    }
    public void deactivate() {
        if(!active) throw new DomainFailure("INVALID_STATE","Vehicle already inactive");
        active=false;contentRevision++;
    }
    public boolean supports(CargoCategory category) {return supported.contains(category);}
    public Long id(){return id;} public long ownerId(){return ownerId;} public String licensePlate(){return licensePlate;}
    public VehicleType type(){return type;} public Capacity maximum(){return maximum;} public Set<CargoCategory> supported(){return supported;}
    public boolean active(){return active;} public long rowVersion(){return rowVersion;} public long contentRevision(){return contentRevision;}
}
