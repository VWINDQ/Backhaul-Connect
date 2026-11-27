package com.backhaulconnect;
import com.backhaulconnect.booking.application.BookingValidation;
import com.backhaulconnect.booking.domain.BookingRepository;
import com.backhaulconnect.trip.domain.TripRepository;
import com.backhaulconnect.shipment.domain.RequestRepository;
import com.backhaulconnect.vehicle.domain.VehicleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import java.util.Map;
abstract class BookingHttpSupport extends CoreHttpSupport {
    @Autowired TripRepository trips;
    @Autowired RequestRepository requests;
    @Autowired VehicleRepository vehicles;
    @Autowired BookingRepository bookings;
    @Autowired BookingValidation validation;
    record Scenario(MockHttpSession carrier,MockHttpSession shipper,String vehicle,String trip,String request) {}
    Scenario scenario() throws Exception {
        var carrier=actor("CARRIER");var shipper=actor("SHIPPER");var vehicle=vehicle(carrier);var trip=expect(201,call("POST","/api/v1/trips",tripBody(vehicle),carrier)).get("id").asString();var request=expect(201,call("POST","/api/v1/requests",requestBody(),shipper)).get("id").asString();return new Scenario(carrier,shipper,vehicle,trip,request);
    }
    String quote(String requestId,String tripId){var request=requests.findById(Long.parseLong(requestId)).orElseThrow();var trip=trips.findById(Long.parseLong(tripId)).orElseThrow();var vehicle=vehicles.findById(trip.vehicleId()).orElseThrow();var result=validation.route(trip,request);return validation.issue(request.shipperId(),trip,request,vehicle,result);}
    String submit(Scenario s) throws Exception {return expect(201,call("POST","/api/v1/bookings",Map.of("requestId",s.request(),"tripId",s.trip(),"quoteToken",quote(s.request(),s.trip())),s.shipper())).get("id").asString();}
    String state(String table,String id){return jdbc.queryForObject("SELECT status FROM "+table+" WHERE id=?",String.class,id);}
    String weight(String id){return jdbc.queryForObject("SELECT remaining_weight_kg FROM backhaul_trips WHERE id=?",java.math.BigDecimal.class,id).toPlainString();}
    int events(String id){return jdbc.queryForObject("SELECT COUNT(*) FROM booking_status_events WHERE booking_id=?",Integer.class,id);}
}
