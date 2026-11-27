package com.backhaulconnect.booking.web;
import com.backhaulconnect.booking.application.BookingService;
import com.backhaulconnect.booking.application.TrackingService;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shared.web.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.net.URI;
import java.util.Map;
@RestController @RequestMapping("/api/v1/bookings")
public final class BookingController {
    private final BookingService service;private final BookingProjection projection;private final TrackingService tracking;
    public BookingController(BookingService service,BookingProjection projection,TrackingService tracking){this.service=service;this.projection=projection;this.tracking=tracking;}
    private BookingProjection.BookingView view(Booking b){return projection.view(b,service.viewer());}
    private long id(String value){return Checks.identifier(value,"id",false);}
    @PostMapping public ResponseEntity<BookingProjection.BookingView> submit(@RequestBody Map<String,Object> body){var input=new Input(body,"requestId","tripId","quoteToken");var b=service.submit(Checks.identifier(input.text("requestId"),"requestId",false),Checks.identifier(input.text("tripId"),"tripId",false),input.text("quoteToken"));return ResponseEntity.created(URI.create("/api/v1/bookings/"+b.id())).body(view(b));}
    @GetMapping public PageSlice<BookingProjection.BookingView> list(@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,@RequestParam(required=false)String status){InputValues.pagination(page,size);var actor=service.viewer();return service.list(page,size,status==null?null:InputValues.enumeration(BookingStatus.class,status,"status")).map(b->projection.view(b,actor));}
    @GetMapping("/{id}") public BookingProjection.BookingView get(@PathVariable String id){return view(service.get(id(id)));}
    @PostMapping("/{id}/accept") public BookingProjection.BookingView accept(@PathVariable String id,@RequestBody Map<String,Object> body){var input=new Input(body,"rowVersion");return view(service.accept(id(id),InputValues.optionalVersion(input)));}
    @PostMapping("/{id}/reject") public BookingProjection.BookingView reject(@PathVariable String id,@RequestBody Map<String,Object> body){var input=new Input(body,"rowVersion","reasonCode");var reason=input.optionalText("reasonCode");if(reason!=null && !reason.equals("CARRIER_REJECTED"))throw DomainFailure.invalid("reasonCode","Invalid rejection reason");return view(service.reject(id(id),InputValues.optionalVersion(input)));}
    @PostMapping("/{id}/cancel") public BookingProjection.BookingView cancel(@PathVariable String id,@RequestBody Map<String,Object> body){var input=new Input(body,"rowVersion","reasonCode");var reason=input.optionalText("reasonCode");if(reason!=null && !java.util.Set.of("SHIPPER_CANCELLED","CARRIER_CANCELLED","PLAN_CHANGED").contains(reason))throw DomainFailure.invalid("reasonCode","Invalid cancellation reason");return view(service.cancel(id(id),InputValues.optionalVersion(input),reason));}
    @PostMapping("/{id}/pickup") public BookingProjection.BookingView pickup(@PathVariable String id,@RequestBody Map<String,Object> body){return track(id,body,TrackingService.Action.PICKUP);}
    @PostMapping("/{id}/start-delivery") public BookingProjection.BookingView start(@PathVariable String id,@RequestBody Map<String,Object> body){return track(id,body,TrackingService.Action.START_DELIVERY);}
    @PostMapping("/{id}/deliver") public BookingProjection.BookingView deliver(@PathVariable String id,@RequestBody Map<String,Object> body){return track(id,body,TrackingService.Action.DELIVER);}
    private BookingProjection.BookingView track(String id,Map<String,Object> body,TrackingService.Action action){var input=new Input(body,"rowVersion");return view(tracking.update(id(id),InputValues.optionalVersion(input),action));}
    public record StatusEventView(String id,String previousStatus,String nextStatus,String actorKind,String actorUserId,String occurredAt,String reasonCode) {}
    @GetMapping("/{id}/history") public PageSlice<StatusEventView> history(@PathVariable String id,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){
        InputValues.pagination(page,size);var events=service.history(id(id));long offset=(long)page*size;return new PageSlice<>(events.stream().skip(offset).limit(size).map(e->new StatusEventView(e.id().toString(),e.previousStatus()==null?null:e.previousStatus().name(),e.nextStatus().name(),e.actor().kind().name(),e.actor().userId()==null?null:e.actor().userId().toString(),Views.instant(e.occurredAt()),e.reasonCode()==null?null:e.reasonCode().name())).toList(),page,size,events.size());
    }

}
