package com.backhaulconnect.booking.infrastructure;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.vehicle.domain.VehicleType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatterBuilder;
import java.util.*;
@Component
public final class BookingInputJson {
    private final ObjectMapper json;
    public BookingInputJson(ObjectMapper json){this.json=json;}
    private String time(Instant v){return new DateTimeFormatterBuilder().appendInstant(6).toFormatter().format(v);}
    private Map<String,Object> map(Object... pairs){var result=new LinkedHashMap<String,Object>();for(int i=0;i<pairs.length;i+=2)result.put((String)pairs[i],pairs[i+1]);return result;}
    private Object capacity(Capacity c){return map("weightKg",c.weightKg().toPlainString(),"volumeM3",c.volumeM3().toPlainString());}
    private Object location(Location l){return map("label",l.label(),"latitude",l.latitude().toPlainString(),"longitude",l.longitude().toPlainString());}
    public String encode(BookingInputSnapshot snapshot){
        var t=snapshot.trip();var r=snapshot.request();var load=t.originalLoad();
        var trip=map("origin",location(t.route().origin()),"destination",location(t.route().destination()),"departureAt",time(t.schedule().start()),"latestArrivalAt",time(t.schedule().end()),"advertisedCapacity",capacity(t.advertised()),"vehicleMaximum",capacity(t.vehicleMaximum()),"maxDetourKm",t.maxDetourKm().toPlainString(),"basePriceThb",t.price().basePriceThb().toPlainString(),"detourRateThbPerKm",t.price().detourRateThbPerKm().toPlainString(),"originalLoad",map("weightKg",load.weightKg()==null?null:load.weightKg().toPlainString(),"volumeM3",load.volumeM3()==null?null:load.volumeM3().toPlainString()));
        var request=map("cargo",map("name",r.cargo().name(),"category",r.cargo().category().name(),"capacity",capacity(r.cargo().capacity())),"pickup",location(r.pickup()),"dropoff",location(r.dropoff()),"earliestPickupAt",time(r.window().earliestPickupAt()),"latestPickupAt",time(r.window().latestPickupAt()),"deliveryDeadlineAt",time(r.window().deliveryDeadlineAt()),"budgetThb",r.budgetThb().toPlainString(),"maxDetourKm",r.maxDetourKm().toPlainString());
        return json.writeValueAsString(map("schemaVersion","1.0.0","carrierId",Long.toString(snapshot.carrierId()),"shipperId",Long.toString(snapshot.shipperId()),"vehicleType",snapshot.vehicleType().name(),"trip",trip,"request",request));
    }
    private String text(JsonNode n,String field){var v=n.get(field);if(v==null || !v.isString())throw new IllegalStateException("Invalid input snapshot");return v.asString();}
    private BigDecimal decimal(JsonNode n,String f,int precision,int scale,boolean zero){return Checks.decimal(text(n,f),f,precision,scale,zero);}
    private BigDecimal load(JsonNode n,String f){return n.get(f).isNull()?null:decimal(n,f,12,3,true);}
    private Instant instant(JsonNode n,String f){return Checks.timestamp(text(n,f),f);}
    private Capacity capacity(JsonNode n){return new Capacity(decimal(n,"weightKg",12,3,true),decimal(n,"volumeM3",12,3,true));}
    private Location location(JsonNode n){return new Location(text(n,"label"),new BigDecimal(text(n,"latitude")),new BigDecimal(text(n,"longitude")));}
    public BookingInputSnapshot decode(String stored){
        if(stored==null)throw new DomainFailure("INVALID_STATE","Historical booking snapshot is unavailable");
        try{
            var n=json.readTree(stored);var t=n.get("trip");var r=n.get("request");var c=r.get("cargo");var load=t.get("originalLoad");
            var trip=new TripPlan(new Route(location(t.get("origin")),location(t.get("destination"))),new TimeRange(instant(t,"departureAt"),instant(t,"latestArrivalAt")),capacity(t.get("advertisedCapacity")),decimal(t,"maxDetourKm",12,3,false),new PricePolicy(decimal(t,"basePriceThb",14,2,true),decimal(t,"detourRateThbPerKm",12,2,true)),new OriginalLoad(load(load,"weightKg"),load(load,"volumeM3")),capacity(t.get("vehicleMaximum")));
            var request=new ShipmentPlan(new Cargo(text(c,"name"),CargoCategory.valueOf(text(c,"category")),capacity(c.get("capacity"))),location(r.get("pickup")),location(r.get("dropoff")),new PickupWindow(instant(r,"earliestPickupAt"),instant(r,"latestPickupAt"),instant(r,"deliveryDeadlineAt")),decimal(r,"budgetThb",14,2,false),decimal(r,"maxDetourKm",12,3,false));
            var snapshot=new BookingInputSnapshot(Checks.identifier(text(n,"carrierId"),"carrierId",false),Checks.identifier(text(n,"shipperId"),"shipperId",false),VehicleType.valueOf(text(n,"vehicleType")),trip,request);
            if(!n.equals(json.readTree(encode(snapshot))))throw new IllegalStateException("Noncanonical input snapshot");return snapshot;
        }catch(RuntimeException invalid){throw new IllegalStateException("Invalid stored booking input snapshot",invalid);}
    }
}
