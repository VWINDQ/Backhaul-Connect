package com.backhaulconnect.shipment.web;
import com.backhaulconnect.shipment.application.RequestService;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shared.web.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Clock;
import java.util.Map;

@RestController @RequestMapping("/api/v1/requests")
public final class RequestController {
    public record CargoView(String name,String category,Views.CapacityView capacity,boolean requiresTemperatureControl,boolean isHazardous) {}
    public record RequestView(String id,CargoView cargo,Views.LocationView pickup,Views.LocationView dropoff,String earliestPickupAt,String latestPickupAt,String deliveryDeadlineAt,String budgetThb,String maxDetourKm,String status,String rowVersion) {}
    private final RequestService service;private final Clock clock;
    public RequestController(RequestService service,Clock clock){this.service=service;this.clock=clock;}
    private RequestView view(ShipmentRequest request){var p=request.plan();return new RequestView(request.id().toString(),new CargoView(p.cargo().name(),p.cargo().category().name(),Views.capacity(p.cargo().capacity()),false,false),Views.location(p.pickup()),Views.location(p.dropoff()),Views.instant(p.window().earliestPickupAt()),Views.instant(p.window().latestPickupAt()),Views.instant(p.window().deliveryDeadlineAt()),p.budgetThb().toPlainString(),p.maxDetourKm().toPlainString(),request.effectiveStatus(Checks.now(clock)).name(),Long.toString(request.rowVersion()));}
    private Cargo cargo(Input input){
        var c=input.child("cargo","name","category","capacity","requiresTemperatureControl","isHazardous");
        if(c.bool("requiresTemperatureControl") || c.bool("isHazardous"))throw DomainFailure.invalid("cargo","Unsupported temperature-controlled or hazardous cargo");
        return new Cargo(c.text("name"),InputValues.enumeration(CargoCategory.class,c.text("category"),"cargo.category"),InputValues.capacity(c,"capacity"));
    }
    private BigDecimal decimal(Input input,String key,int precision,int scale){return Checks.decimal(input.text(key),key,precision,scale,false);}
    @PostMapping public ResponseEntity<RequestView> create(@RequestBody Map<String,Object> body){
        var input=new Input(body,"cargo","pickup","dropoff","earliestPickupAt","latestPickupAt","deliveryDeadlineAt","budgetThb","maxDetourKm");
        var plan=new ShipmentPlan(cargo(input),InputValues.location(input,"pickup"),InputValues.location(input,"dropoff"),new PickupWindow(Checks.timestamp(input.text("earliestPickupAt"),"earliestPickupAt"),Checks.timestamp(input.text("latestPickupAt"),"latestPickupAt"),Checks.timestamp(input.text("deliveryDeadlineAt"),"deliveryDeadlineAt")),decimal(input,"budgetThb",14,2),decimal(input,"maxDetourKm",12,3));
        var request=service.create(plan);return ResponseEntity.created(URI.create("/api/v1/requests/"+request.id())).body(view(request));
    }
    @GetMapping public PageSlice<RequestView> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(required=false) String status){InputValues.pagination(page,size);return service.list(page,size,status==null?null:InputValues.enumeration(RequestStatus.class,status,"status")).map(this::view);}
    @GetMapping("/{id}") public RequestView get(@PathVariable String id){return view(service.get(Checks.identifier(id,"id",false)));}
    @PatchMapping("/{id}") public RequestView edit(@PathVariable String id,@RequestBody Map<String,Object> body){
        var input=new Input(body,"cargo","pickup","dropoff","earliestPickupAt","latestPickupAt","deliveryDeadlineAt","budgetThb","maxDetourKm","rowVersion");input.requireEdit("cargo","pickup","dropoff","earliestPickupAt","latestPickupAt","deliveryDeadlineAt","budgetThb","maxDetourKm");
        var changes=new RequestService.Changes(input.has("cargo")?cargo(input):null,input.has("pickup")?InputValues.location(input,"pickup"):null,input.has("dropoff")?InputValues.location(input,"dropoff"):null,input.has("earliestPickupAt")?Checks.timestamp(input.text("earliestPickupAt"),"earliestPickupAt"):null,input.has("latestPickupAt")?Checks.timestamp(input.text("latestPickupAt"),"latestPickupAt"):null,input.has("deliveryDeadlineAt")?Checks.timestamp(input.text("deliveryDeadlineAt"),"deliveryDeadlineAt"):null,input.has("budgetThb")?decimal(input,"budgetThb",14,2):null,input.has("maxDetourKm")?decimal(input,"maxDetourKm",12,3):null);
        return view(service.edit(Checks.identifier(id,"id",false),Checks.identifier(input.text("rowVersion"),"rowVersion",true),changes));
    }
    @PostMapping("/{id}/cancel") public RequestView cancel(@PathVariable String id,@RequestBody Map<String,Object> body){var input=new Input(body,"rowVersion","reasonCode");return view(service.cancel(Checks.identifier(id,"id",false),InputValues.optionalVersion(input),InputValues.cancellationReason(input,"SHIPPER_CANCELLED")));}
}
