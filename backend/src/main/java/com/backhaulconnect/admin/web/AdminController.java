package com.backhaulconnect.admin.web;

import com.backhaulconnect.account.domain.AccountStatus;
import com.backhaulconnect.admin.application.AdminService;
import com.backhaulconnect.booking.domain.BookingStatus;
import com.backhaulconnect.impact.application.ImpactService;
import com.backhaulconnect.impact.web.ImpactProjection;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shared.web.*;
import com.backhaulconnect.shipment.domain.RequestStatus;
import com.backhaulconnect.trip.domain.TripStatus;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public final class AdminController {
    private final AdminService service;private final AdminProjection projection;
    private final ImpactService impact;private final ImpactProjection impacts;
    public AdminController(AdminService service,AdminProjection projection,ImpactService impact,ImpactProjection impacts) {
        this.service=service;this.projection=projection;this.impact=impact;this.impacts=impacts;
    }
    private <E extends Enum<E>> E status(Class<E> type,String value) {
        return value==null?null:InputValues.enumeration(type,value,"status");
    }
    @GetMapping("/users") public PageSlice<AdminProjection.UserView> users(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size,@RequestParam(required=false) String status) {
        InputValues.pagination(page,size);return service.users(page,size,status(AccountStatus.class,status)).map(projection::user);
    }
    private AdminProjection.UserView change(String id,Map<String,Object> body,boolean suspend) {
        var input=new Input(body,"rowVersion");
        return projection.user(service.changeStatus(Checks.identifier(id,"id",false),InputValues.optionalVersion(input),suspend));
    }
    @PostMapping("/users/{id}/suspend") public AdminProjection.UserView suspend(@PathVariable String id,@RequestBody Map<String,Object> body) {
        return change(id,body,true);
    }
    @PostMapping("/users/{id}/reactivate") public AdminProjection.UserView reactivate(@PathVariable String id,@RequestBody Map<String,Object> body) {
        return change(id,body,false);
    }
    @GetMapping("/trips") public PageSlice<AdminProjection.TripView> trips(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size,@RequestParam(required=false) String status) {
        InputValues.pagination(page,size);return service.trips(page,size,status(TripStatus.class,status)).map(projection::trip);
    }
    @GetMapping("/requests") public PageSlice<AdminProjection.RequestView> requests(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size,@RequestParam(required=false) String status) {
        InputValues.pagination(page,size);return service.requests(page,size,status(RequestStatus.class,status)).map(projection::request);
    }
    @GetMapping("/bookings") public PageSlice<AdminProjection.BookingView> bookings(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size,@RequestParam(required=false) String status) {
        InputValues.pagination(page,size);return service.bookings(page,size,status(BookingStatus.class,status)).map(projection::booking);
    }
    @GetMapping("/impact") public ImpactProjection.ImpactView impact(@RequestParam String from,@RequestParam String to) {
        return impacts.view(impact.summary(Checks.timestamp(from,"from"),Checks.timestamp(to,"to"),true));
    }
}
