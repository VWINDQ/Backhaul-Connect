package com.backhaulconnect.trip.web;
import com.backhaulconnect.trip.application.TripService;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shared.web.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Clock;
import java.util.Map;

@RestController @RequestMapping("/api/v1/trips")
public final class TripController {
    public record OriginalLoadView(String weightKg,String volumeM3) {}
    public record TripView(String id,String vehicleId,Views.LocationView origin,Views.LocationView destination,String departureAt,String latestArrivalAt,Views.CapacityView advertisedCapacity,Views.CapacityView remainingCapacity,String maxDetourKm,String basePriceThb,String detourRateThbPerKm,OriginalLoadView originalLoad,String status,String rowVersion) {}
    private final TripService service;private final Clock clock;
    public TripController(TripService service,Clock clock){this.service=service;this.clock=clock;}
    private TripView view(BackhaulTrip trip){var p=trip.plan();var load=p.originalLoad();return new TripView(trip.id().toString(),Long.toString(trip.vehicleId()),Views.location(p.route().origin()),Views.location(p.route().destination()),Views.instant(p.schedule().start()),Views.instant(p.schedule().end()),Views.capacity(p.advertised()),Views.capacity(trip.remaining()),p.maxDetourKm().toPlainString(),p.price().basePriceThb().toPlainString(),p.price().detourRateThbPerKm().toPlainString(),new OriginalLoadView(load.weightKg()==null?null:load.weightKg().setScale(3).toPlainString(),load.volumeM3()==null?null:load.volumeM3().setScale(3).toPlainString()),trip.effectiveStatus(Checks.now(clock)).name(),Long.toString(trip.rowVersion()));}
    private BigDecimal decimal(Input input,String key,int precision,int scale,boolean zero){return Checks.decimal(input.text(key),key,precision,scale,zero);}
    private OriginalLoad load(Input input){
        if(!input.has("originalLoad") || input.isNull("originalLoad"))return new OriginalLoad(null,null);
        var load=input.child("originalLoad","weightKg","volumeM3");
        return new OriginalLoad(!load.has("weightKg") || load.isNull("weightKg")?null:Checks.decimal(load.text("weightKg"),"originalLoad.weightKg",12,3,true),!load.has("volumeM3") || load.isNull("volumeM3")?null:Checks.decimal(load.text("volumeM3"),"originalLoad.volumeM3",12,3,true));
    }
    @PostMapping public ResponseEntity<TripView> create(@RequestBody Map<String,Object> body){
        var input=new Input(body,"vehicleId","origin","destination","departureAt","latestArrivalAt","advertisedCapacity","maxDetourKm","basePriceThb","detourRateThbPerKm","originalLoad");
        var draft=new TripService.Draft(new Route(InputValues.location(input,"origin"),InputValues.location(input,"destination")),new TimeRange(Checks.timestamp(input.text("departureAt"),"departureAt"),Checks.timestamp(input.text("latestArrivalAt"),"latestArrivalAt")),InputValues.capacity(input,"advertisedCapacity"),decimal(input,"maxDetourKm",12,3,false),new PricePolicy(decimal(input,"basePriceThb",14,2,true),decimal(input,"detourRateThbPerKm",12,2,true)),load(input));
        var trip=service.create(Checks.identifier(input.text("vehicleId"),"vehicleId",false),draft);return ResponseEntity.created(URI.create("/api/v1/trips/"+trip.id())).body(view(trip));
    }
    @GetMapping public PageSlice<TripView> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(required=false) String status){InputValues.pagination(page,size);return service.list(page,size,status==null?null:InputValues.enumeration(TripStatus.class,status,"status")).map(this::view);}
    @GetMapping("/{id}") public TripView get(@PathVariable String id){return view(service.get(Checks.identifier(id,"id",false)));}
    @PatchMapping("/{id}") public TripView edit(@PathVariable String id,@RequestBody Map<String,Object> body){
        var input=new Input(body,"origin","destination","departureAt","latestArrivalAt","advertisedCapacity","maxDetourKm","basePriceThb","detourRateThbPerKm","originalLoad","rowVersion");input.requireEdit("origin","destination","departureAt","latestArrivalAt","advertisedCapacity","maxDetourKm","basePriceThb","detourRateThbPerKm","originalLoad");
        var changes=new TripService.Changes(input.has("origin")?InputValues.location(input,"origin"):null,input.has("destination")?InputValues.location(input,"destination"):null,input.has("departureAt")?Checks.timestamp(input.text("departureAt"),"departureAt"):null,input.has("latestArrivalAt")?Checks.timestamp(input.text("latestArrivalAt"),"latestArrivalAt"):null,input.has("advertisedCapacity")?InputValues.capacity(input,"advertisedCapacity"):null,input.has("maxDetourKm")?decimal(input,"maxDetourKm",12,3,false):null,input.has("basePriceThb")?decimal(input,"basePriceThb",14,2,true):null,input.has("detourRateThbPerKm")?decimal(input,"detourRateThbPerKm",12,2,true):null,input.has("originalLoad")?load(input):null);
        return view(service.edit(Checks.identifier(id,"id",false),Checks.identifier(input.text("rowVersion"),"rowVersion",true),changes));
    }
    @PostMapping("/{id}/cancel") public TripView cancel(@PathVariable String id,@RequestBody Map<String,Object> body){var input=new Input(body,"rowVersion","reasonCode");return view(service.cancel(Checks.identifier(id,"id",false),InputValues.optionalVersion(input),InputValues.cancellationReason(input,"CARRIER_CANCELLED")));}
}
