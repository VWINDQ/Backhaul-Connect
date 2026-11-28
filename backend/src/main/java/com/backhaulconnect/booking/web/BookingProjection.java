package com.backhaulconnect.booking.web;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shared.web.Views;
import org.springframework.stereotype.Component;
import java.math.*;
import java.time.Clock;
import java.util.*;
@Component
public final class BookingProjection {
    public record ExactLocation(String precision,String label,String latitude,String longitude) {}
    public record GridCell(String south,String west,String north,String east) {}
    public record GeneralizedLocation(String precision,String label,GridCell gridCell) {}
    public record CargoView(String name,String category,Views.CapacityView capacity) {}
    public record ShipmentView(Object pickup,Object dropoff,String earliestPickupAt,String latestPickupAt,String deliveryDeadlineAt) {}
    public record PriceInformation(String currency,String basePriceThb,String detourRateThbPerKm,String detourKm,String quotedAmountThb,String quotedAt) {}
    public record Contact(String name,String phone) {}
    public record Contacts(Contact carrier,Contact shipper) {}
    public record Visibility(String locationPrecision,boolean geometryRedacted,boolean contactsVisible) {}
    public record RouteSummary(Object origin,Object destination,String originalDistanceKm,String newDistanceKm,String detourKm,String estimatedPickupAt,String estimatedDeliveryAt,String estimatedTripArrivalAt,String sourceKind,GeometryView originalGeometry,GeometryView newGeometry) {}
    public record GeometryView(String type,List<List<BigDecimal>> coordinates) {}
    public record BookingView(String id,String tripId,String requestId,String status,String quotedAmountThb,String quotedAt,Views.CapacityView cargoCapacity,CargoView cargo,ShipmentView shipment,PriceInformation priceInformation,Contacts contacts,Visibility visibility,RouteSummary estimatedRouteSummary,String createdAt,String updatedAt,String acceptedAt,String deliveredAt,String rowVersion,List<String> allowedActions) {}
    private final AccountRepository accounts;private final Clock clock;
    public BookingProjection(AccountRepository accounts,Clock clock){this.accounts=accounts;this.clock=clock;}
    private Object location(Location l,boolean exact){
        if(exact)return new ExactLocation("EXACT",l.label(),l.latitude().toPlainString(),l.longitude().toPlainString());
        return com.backhaulconnect.shared.web.LocationPrivacy.generalized(l);
    }
    private GeometryView geometry(Geometry geometry){return geometry==null?null:new GeometryView("LineString",geometry.coordinates());}
    private Contact contact(long id){var user=accounts.findById(id).orElseThrow(()->new IllegalStateException("Booking party missing"));return new Contact(user.name(),user.phone());}
    private List<String> allowedActions(Booking booking, boolean carrier, boolean shipper) {
        var actions = new ArrayList<String>();
        var now = Checks.now(clock);
        boolean due = !now.isBefore(booking.input().trip().schedule().start())
                || booking.input().request().window().expired(now);
        switch (booking.status()) {
            case PENDING -> {
                if (!due && carrier) {
                    actions.add("ACCEPT");
                    actions.add("REJECT");
                }
                if (!due && shipper) {
                    actions.add("CANCEL");
                }
            }
            case ACCEPTED -> {
                actions.add("CANCEL");
                if (carrier) actions.add("PICKUP");
            }
            case PICKED_UP -> {
                if (carrier) actions.add("START_DELIVERY");
            }
            case IN_TRANSIT -> {
                if (carrier) actions.add("DELIVER");
            }
            default -> { }
        }
        return List.copyOf(actions);
    }

    public BookingView view(Booking b,User actor){
        b.requireParty(actor.id());var carrier=actor.id()==b.input().carrierId();var shipper=actor.id()==b.input().shipperId();var active=b.status().operational();var exactHistory=b.status()==BookingStatus.DELIVERED;var allExact=active || exactHistory;
        var cargo=b.input().request().cargo();var shipment=b.input().request();var quote=b.quote();var inputRoute=b.input().trip().route();var evidence=b.acceptedEvidence()==null?quote.evidence():b.acceptedEvidence();var metrics=evidence.metrics();var etas=evidence.etas();
        var original=allExact || carrier?geometry(metrics.originalGeometry()):null;var rerouted=allExact?geometry(metrics.newGeometry()):null;boolean redacted=!allExact;
        var summary=new RouteSummary(location(inputRoute.origin(),allExact || carrier),location(inputRoute.destination(),allExact || carrier),metrics.originalDistanceKm().toPlainString(),metrics.newDistanceKm().toPlainString(),metrics.detourKm().toPlainString(),Views.instant(etas.pickupStartAt()),Views.instant(etas.deliveryCompleteAt()),Views.instant(etas.tripArrivalAt()),metrics.source().kind().name(),original,rerouted);
        List<String> actions = allowedActions(b, carrier, shipper);
        return new BookingView(b.id().toString(),Long.toString(b.tripId()),Long.toString(b.requestId()),b.status().name(),quote.amountThb().toPlainString(),Views.instant(quote.quotedAt()),Views.capacity(cargo.capacity()),new CargoView(cargo.name(),cargo.category().name(),Views.capacity(cargo.capacity())),new ShipmentView(location(shipment.pickup(),allExact || shipper),location(shipment.dropoff(),allExact || shipper),Views.instant(shipment.window().earliestPickupAt()),Views.instant(shipment.window().latestPickupAt()),Views.instant(shipment.window().deliveryDeadlineAt())),new PriceInformation("THB",quote.price().basePriceThb().toPlainString(),quote.price().detourRateThbPerKm().toPlainString(),quote.evidence().metrics().detourKm().toPlainString(),quote.amountThb().toPlainString(),Views.instant(quote.quotedAt())),active?new Contacts(contact(b.input().carrierId()),contact(b.input().shipperId())):null,new Visibility(allExact?"EXACT":"MIXED",redacted,active),summary,Views.instant(b.createdAt()),Views.instant(b.updatedAt()),Views.instant(b.acceptedAt()),Views.instant(b.deliveredAt()),Long.toString(b.rowVersion()),List.copyOf(actions));
    }
}
