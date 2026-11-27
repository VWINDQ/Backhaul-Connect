package com.backhaulconnect.admin.web;

import com.backhaulconnect.account.domain.User;
import com.backhaulconnect.admin.domain.AdminRepository;
import com.backhaulconnect.shared.web.*;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class AdminProjection {
    public record UserView(String id,String name,String email,String phone,String role,String status,String rowVersion) {}
    public record TripView(String id,String vehicleId,LocationPrivacy.GeneralizedLocation origin,LocationPrivacy.GeneralizedLocation destination,
                           String departureAt,String latestArrivalAt,Views.CapacityView remainingCapacity,String status,String rowVersion) {}
    public record CargoView(String name,String category,Views.CapacityView capacity,boolean requiresTemperatureControl,boolean isHazardous) {}
    public record RequestView(String id,CargoView cargo,LocationPrivacy.GeneralizedLocation pickup,LocationPrivacy.GeneralizedLocation dropoff,
                              String earliestPickupAt,String latestPickupAt,String deliveryDeadlineAt,String budgetThb,String status,String rowVersion) {}
    public record Shipment(LocationPrivacy.GeneralizedLocation pickup,LocationPrivacy.GeneralizedLocation dropoff,
                           String earliestPickupAt,String latestPickupAt,String deliveryDeadlineAt) {}
    public record RouteSummary(LocationPrivacy.GeneralizedLocation origin,LocationPrivacy.GeneralizedLocation destination,
                               Object originalGeometry,Object newGeometry) {}
    public record Visibility(String locationPrecision,boolean geometryRedacted,boolean contactsVisible) {}
    public record BookingView(String id,String tripId,String requestId,String status,String quotedAmountThb,CargoView cargo,Shipment shipment,
                              RouteSummary estimatedRouteSummary,Object contacts,Visibility visibility,String createdAt,String acceptedAt,
                              String deliveredAt,String rowVersion,List<String> allowedActions) {}
    public UserView user(User user) {
        return new UserView(user.id().toString(),user.name(),user.email(),user.phone(),user.role().name(),user.status().name(),Long.toString(user.rowVersion()));
    }
    public UserView user(AdminRepository.UserSummary user) {
        return new UserView(Long.toString(user.id()),user.name(),user.email(),user.phone(),user.role().name(),user.status().name(),Long.toString(user.rowVersion()));
    }
    public TripView trip(AdminRepository.TripSummary trip) {
        return new TripView(Long.toString(trip.id()),Long.toString(trip.vehicleId()),LocationPrivacy.generalized(trip.origin()),
                LocationPrivacy.generalized(trip.destination()),Views.instant(trip.departureAt()),Views.instant(trip.latestArrivalAt()),
                Views.capacity(trip.remainingCapacity()),trip.status().name(),Long.toString(trip.rowVersion()));
    }
    private CargoView cargo(com.backhaulconnect.shipment.domain.Cargo cargo) {
        return new CargoView(cargo.name(),cargo.category().name(),Views.capacity(cargo.capacity()),false,false);
    }
    public RequestView request(AdminRepository.RequestSummary request) {
        var p=request.plan();var w=p.window();
        return new RequestView(Long.toString(request.id()),cargo(p.cargo()),LocationPrivacy.generalized(p.pickup()),LocationPrivacy.generalized(p.dropoff()),
                Views.instant(w.earliestPickupAt()),Views.instant(w.latestPickupAt()),Views.instant(w.deliveryDeadlineAt()),
                p.budgetThb().toPlainString(),request.status().name(),Long.toString(request.rowVersion()));
    }
    public BookingView booking(AdminRepository.BookingSummary booking) {
        var p=booking.input().request();var w=p.window();var route=booking.input().trip().route();
        return new BookingView(Long.toString(booking.id()),Long.toString(booking.tripId()),Long.toString(booking.requestId()),booking.status().name(),
                booking.quotedAmountThb().toPlainString(),cargo(p.cargo()),
                new Shipment(LocationPrivacy.generalized(p.pickup()),LocationPrivacy.generalized(p.dropoff()),Views.instant(w.earliestPickupAt()),
                        Views.instant(w.latestPickupAt()),Views.instant(w.deliveryDeadlineAt())),
                new RouteSummary(LocationPrivacy.generalized(route.origin()),LocationPrivacy.generalized(route.destination()),null,null),
                null,new Visibility("APPROXIMATE",true,false),Views.instant(booking.createdAt()),Views.instant(booking.acceptedAt()),
                Views.instant(booking.deliveredAt()),Long.toString(booking.rowVersion()),List.of());
    }
}
