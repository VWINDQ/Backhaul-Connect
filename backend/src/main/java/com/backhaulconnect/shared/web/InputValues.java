package com.backhaulconnect.shared.web;

import com.backhaulconnect.shared.domain.*;
import java.math.BigDecimal;
import java.util.*;

public final class InputValues {
    private InputValues() {}
    public static Capacity capacity(Input input,String key) {
        var value=input.child(key,"weightKg","volumeM3");
        return new Capacity(Checks.decimal(value.text("weightKg"),input.path(key)+".weightKg",12,3,false),
                Checks.decimal(value.text("volumeM3"),input.path(key)+".volumeM3",12,3,false));
    }
    private static BigDecimal coordinate(String value,String field) {
        if(value.length()>12 || !value.matches("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]{1,6})?"))
            throw DomainFailure.invalid(field,"Use a coordinate decimal string with at most 6 places");
        return new BigDecimal(value);
    }
    public static Location location(Input input,String key) {
        var value=input.child(key,"label","latitude","longitude");
        return new Location(value.text("label"),coordinate(value.text("latitude"),key+".latitude"),coordinate(value.text("longitude"),key+".longitude"));
    }
    public static <E extends Enum<E>> E enumeration(Class<E> type,String value,String field) {
        try {return Enum.valueOf(type,value);} catch(RuntimeException invalid) {throw DomainFailure.invalid(field,"Unsupported enum value");}
    }
    public static Set<CargoCategory> categories(Input input) {
        var values=input.strings("supportedCargo");
        if(values.isEmpty() || new HashSet<>(values).size()!=values.size()) throw DomainFailure.invalid("supportedCargo","Provide a nonempty unique category list");
        var result=EnumSet.noneOf(CargoCategory.class);
        values.forEach(value->result.add(enumeration(CargoCategory.class,value,"supportedCargo")));
        return Set.copyOf(result);
    }
    public static void pagination(int page,int size) {
        if(page<0)throw DomainFailure.invalid("page","Page must be nonnegative");
        if(size<1 || size>100)throw DomainFailure.invalid("size","Size must be between 1 and 100");
    }
    public static Long optionalVersion(Input input) {return input.has("rowVersion")?Checks.identifier(input.text("rowVersion"),"rowVersion",true):null;}
    public static String cancellationReason(Input input,String actorDefault) {
        String reason=input.optionalText("reasonCode");
        if(reason==null)return actorDefault;
        if(!reason.equals(actorDefault) && !reason.equals("PLAN_CHANGED"))throw DomainFailure.invalid("reasonCode","Reason is not permitted for this action/actor");
        return reason;
    }
}
