package com.backhaulconnect.shipment.domain;
import com.backhaulconnect.shared.domain.*;
public record Cargo(String name,CargoCategory category,Capacity capacity) {
    public Cargo {
        name=Checks.text(name,"cargo.name",120);
        if(category==null || capacity==null) throw DomainFailure.invalid("cargo","Cargo category/capacity required");
        capacity.requirePositive();
    }
}
