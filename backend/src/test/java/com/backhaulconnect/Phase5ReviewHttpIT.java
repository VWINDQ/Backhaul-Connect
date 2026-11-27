package com.backhaulconnect;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class Phase5ReviewHttpIT extends BookingHttpSupport {
    private String create(Scenario scenario, String token) throws Exception {
        return expect(201, call("POST", "/api/v1/bookings", Map.of(
                "requestId", scenario.request(), "tripId", scenario.trip(), "quoteToken", token),
                scenario.shipper())).get("id").asString();
    }

    @Test void ISSUE01_carrierCannotCancelPendingEvenWhenExpiryIsDue() throws Exception {
        var scenario = scenario();
        String id = submit(scenario);
        var carrierView = expect(200, call("GET", "/api/v1/bookings/" + id, null, scenario.carrier()));
        var shipperView = expect(200, call("GET", "/api/v1/bookings/" + id, null, scenario.shipper()));
        assertEquals(List.of("ACCEPT", "REJECT"), json.convertValue(carrierView.get("allowedActions"), List.class));
        assertEquals(List.of("CANCEL"), json.convertValue(shipperView.get("allowedActions"), List.class));
        var before = jdbc.queryForMap("SELECT status,row_version,updated_at FROM bookings WHERE id=?", id);
        var tripBefore = jdbc.queryForMap("SELECT status,row_version,remaining_weight_kg,remaining_volume_m3 FROM backhaul_trips WHERE id=?", scenario.trip());
        var requestBefore = jdbc.queryForMap("SELECT status,row_version FROM shipment_requests WHERE id=?", scenario.request());
        for (var body : List.of(Map.<String,Object>of(), Map.<String,Object>of("reasonCode", "PLAN_CHANGED"))) {
            assertEquals("FORBIDDEN", expect(403, call("POST", "/api/v1/bookings/" + id + "/cancel", body, scenario.carrier())).get("code").asString());
        }
        clock.set(Instant.parse("2026-12-10T01:00:00Z"));
        expect(403, call("POST", "/api/v1/bookings/" + id + "/cancel", Map.of(), scenario.carrier()));
        assertEquals(before, jdbc.queryForMap("SELECT status,row_version,updated_at FROM bookings WHERE id=?", id));
        assertEquals(tripBefore, jdbc.queryForMap("SELECT status,row_version,remaining_weight_kg,remaining_volume_m3 FROM backhaul_trips WHERE id=?", scenario.trip()));
        assertEquals(requestBefore, jdbc.queryForMap("SELECT status,row_version FROM shipment_requests WHERE id=?", scenario.request()));
        assertEquals(1, events(id));
    }

    @Test void ISSUE01_shipperPendingCancelAndCarrierRejectRemainAuthorized() throws Exception {
        var scenario = scenario();
        String id = submit(scenario);
        expect(200, call("POST", "/api/v1/bookings/" + id + "/cancel", Map.of(), scenario.shipper()));
        assertEquals("CANCELLED", state("bookings", id));
        assertEquals("600.000", weight(scenario.trip()));
        assertEquals("OPEN", state("shipment_requests", scenario.request()));
        expect(409, call("POST", "/api/v1/bookings/" + id + "/cancel", Map.of(), scenario.shipper()));
        assertEquals(2, events(id));
        String second = submit(scenario);
        expect(200, call("POST", "/api/v1/bookings/" + second + "/reject", Map.of(), scenario.carrier()));
        assertEquals("REJECTED", state("bookings", second));
        assertEquals("CARRIER_REJECTED", jdbc.queryForObject("SELECT reason_code FROM booking_status_events WHERE booking_id=? ORDER BY id DESC LIMIT 1", String.class, second));
    }

    @ParameterizedTest @ValueSource(strings = {"CARRIER", "SHIPPER"})
    void AC50_51_bothAcceptedPartiesCanCancelExactlyOnce(String role) throws Exception {
        var scenario = scenario();
        String id = submit(scenario);
        expect(200, call("POST", "/api/v1/bookings/" + id + "/accept", Map.of(), scenario.carrier()));
        var party = role.equals("CARRIER") ? scenario.carrier() : scenario.shipper();
        var view = expect(200, call("GET", "/api/v1/bookings/" + id, null, party));
        assertTrue(json.convertValue(view.get("allowedActions"), List.class).contains("CANCEL"));
        expect(200, call("POST", "/api/v1/bookings/" + id + "/cancel", Map.of(), party));
        expect(409, call("POST", "/api/v1/bookings/" + id + "/cancel", Map.of(), party));
        assertEquals("600.000", weight(scenario.trip()));
        assertEquals("OPEN", state("backhaul_trips", scenario.trip()));
        assertEquals(3, events(id));
    }

    @ParameterizedTest @ValueSource(strings = {"REJECT", "PENDING_CANCEL", "ACCEPTED_CANCEL"})
    void TC11_terminalBookingDoesNotConsumeStillValidScopedQuote(String terminal) throws Exception {
        var scenario = scenario();
        String token = quote(scenario.request(), scenario.trip());
        String first = create(scenario, token);
        if (terminal.equals("ACCEPTED_CANCEL")) {
            expect(200, call("POST", "/api/v1/bookings/" + first + "/accept", Map.of(), scenario.carrier()));
        }
        String command = terminal.equals("REJECT") ? "reject" : "cancel";
        var actor = terminal.equals("REJECT") ? scenario.carrier() : scenario.shipper();
        expect(200, call("POST", "/api/v1/bookings/" + first + "/" + command, Map.of(), actor));
        int oldEvents = events(first);
        String second = create(scenario, token);
        assertNotEquals(first, second);
        assertEquals(oldEvents, events(first));
        assertEquals("PENDING", state("bookings", second));
        assertEquals("600.000", weight(scenario.trip()));
        expect(409, call("POST", "/api/v1/bookings", Map.of("requestId", scenario.request(), "tripId", scenario.trip(), "quoteToken", token), scenario.shipper()));
        expect(200, call("POST", "/api/v1/bookings/" + second + "/cancel", Map.of(), scenario.shipper()));
        clock.set(Instant.parse("2026-12-01T00:10:00Z"));
        assertEquals("STALE_QUOTE", expect(409, call("POST", "/api/v1/bookings", Map.of("requestId", scenario.request(), "tripId", scenario.trip(), "quoteToken", token), scenario.shipper())).get("code").asString());
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM bookings", Integer.class));
    }
}
