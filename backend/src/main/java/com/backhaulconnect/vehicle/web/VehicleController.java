package com.backhaulconnect.vehicle.web;
import com.backhaulconnect.vehicle.application.VehicleService;
import com.backhaulconnect.vehicle.domain.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shared.web.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.*;

@RestController @RequestMapping("/api/v1/vehicles")
public final class VehicleController {
    public record VehicleView(String id,String vehicleType,String licensePlate,Views.CapacityView maximumCapacity,List<String> supportedCargo,boolean active,String rowVersion) {
        static VehicleView of(Vehicle vehicle){return new VehicleView(vehicle.id().toString(),vehicle.type().name(),vehicle.licensePlate(),Views.capacity(vehicle.maximum()),vehicle.supported().stream().map(Enum::name).sorted().toList(),vehicle.active(),Long.toString(vehicle.rowVersion()));}
    }
    private final VehicleService service;
    public VehicleController(VehicleService service){this.service=service;}
    @PostMapping public ResponseEntity<VehicleView> create(@RequestBody Map<String,Object> body){
        var input=new Input(body,"licensePlate","vehicleType","maximumCapacity","supportedCargo");
        var vehicle=service.create(input.text("licensePlate"),InputValues.enumeration(VehicleType.class,input.text("vehicleType"),"vehicleType"),InputValues.capacity(input,"maximumCapacity"),InputValues.categories(input));
        return ResponseEntity.created(URI.create("/api/v1/vehicles/"+vehicle.id())).body(VehicleView.of(vehicle));
    }
    @GetMapping public PageSlice<VehicleView> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){InputValues.pagination(page,size);return service.list(page,size).map(VehicleView::of);}
    @GetMapping("/{id}") public VehicleView get(@PathVariable String id){return VehicleView.of(service.get(Checks.identifier(id,"id",false)));}
    @PatchMapping("/{id}") public VehicleView edit(@PathVariable String id,@RequestBody Map<String,Object> body){
        var input=new Input(body,"licensePlate","vehicleType","maximumCapacity","supportedCargo","rowVersion");input.requireEdit("licensePlate","vehicleType","maximumCapacity","supportedCargo");
        var changes=new VehicleService.Changes(input.optionalText("licensePlate"),input.has("vehicleType")?InputValues.enumeration(VehicleType.class,input.text("vehicleType"),"vehicleType"):null,input.has("maximumCapacity")?InputValues.capacity(input,"maximumCapacity"):null,input.has("supportedCargo")?InputValues.categories(input):null);
        return VehicleView.of(service.edit(Checks.identifier(id,"id",false),Checks.identifier(input.text("rowVersion"),"rowVersion",true),changes));
    }
    @PostMapping("/{id}/deactivate") public VehicleView deactivate(@PathVariable String id,@RequestBody Map<String,Object> body){var input=new Input(body,"rowVersion");return VehicleView.of(service.deactivate(Checks.identifier(id,"id",false),InputValues.optionalVersion(input)));}
}
