package com.backhaulconnect;

import com.backhaulconnect.matching.application.CandidateRetrieval;
import com.backhaulconnect.shared.domain.DomainFailure;
import jakarta.persistence.EntityManagerFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import static org.junit.jupiter.api.Assertions.*;

class CandidateRetrievalIT extends BookingHttpSupport {
    @Autowired CandidateRetrieval retrieval;
    @Autowired EntityManagerFactory entities;

    private CandidateRetrieval.SearchContext search(String request, MockHttpSession session) {
        SecurityContextHolder.setContext((SecurityContext) session.getAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY));
        try {
            return retrieval.load(Long.parseLong(request));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private String trip(MockHttpSession carrier, Map<String,Object> vehicleBody, String weight, String volume) throws Exception {
        String vehicle = expect(201, call("POST", "/api/v1/vehicles", vehicleBody, carrier)).get("id").asString();
        var tripBody = tripBody(vehicle);
        tripBody.put("advertisedCapacity", capacity(weight, volume));
        return expect(201, call("POST", "/api/v1/trips", tripBody, carrier)).get("id").asString();
    }

    @Test void FR18_19_completeCandidateSetHasConstantQueryCountAndNoWritesOrRouting() throws Exception {
        var scenario = scenario();
        for (int i = 0; i < 24; i++) trip(scenario.carrier(), vehicleBody(), "600", "2.4");
        routing.beforeReturn.set(() -> { throw new AssertionError("Candidate retrieval must not route"); });
        var before = jdbc.queryForList("SELECT id,row_version,status,remaining_weight_kg,remaining_volume_m3 FROM backhaul_trips ORDER BY id");
        var statistics = entities.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        var result = search(scenario.request(), scenario.shipper());
        long statements = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        assertEquals(25, result.candidates().evaluatedCount());
        assertEquals(25, result.candidates().candidates().size(), "No default page-size truncation");
        assertTrue(statements <= 8, "Expected bounded joined/bulk reads, actual=" + statements);
        assertEquals(before, jdbc.queryForList("SELECT id,row_version,status,remaining_weight_kg,remaining_volume_m3 FROM backhaul_trips ORDER BY id"));
        assertEquals("OPEN", state("shipment_requests", scenario.request()));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM bookings", Integer.class));
        Files.writeString(Path.of("target/candidate-retrieval-statistics.json"), json.writeValueAsString(Map.of(
                "candidateCount", 25, "preparedStatements", statements, "routingCalls", 0, "purpose", "query-count regression, not a performance benchmark")));
    }

    @Test void AC24_27_basicConstraintsFilterBeforeRoutingWithExactCapacityBounds() throws Exception {
        var scenario = scenario();
        String exact = trip(scenario.carrier(), vehicleBody(), "300", "1.2");
        trip(scenario.carrier(), vehicleBody(), "299.999", "2.4");
        trip(scenario.carrier(), vehicleBody(), "600", "1.199");
        var agriculture = vehicleBody();
        agriculture.put("supportedCargo", List.of("AGRICULTURAL"));
        trip(scenario.carrier(), agriculture, "600", "2.4");
        var result = search(scenario.request(), scenario.shipper());
        assertEquals(5, result.candidates().evaluatedCount(), "Availability cohort counted before cargo filtering");
        assertEquals(List.of(Long.parseLong(scenario.trip()), Long.parseLong(exact)), result.candidates().candidates().stream().map(c -> c.trip().id()).toList());
    }

    @Test void expiredInactiveSuspendedAndUnavailableSchedulesAreExcluded() throws Exception {
        var scenario = scenario();
        var otherCarrier = actor("CARRIER");
        String suspended = trip(otherCarrier, vehicleBody(), "600", "2.4");
        jdbc.update("UPDATE users SET status='SUSPENDED' WHERE id=(SELECT owner_id FROM vehicles WHERE id=(SELECT vehicle_id FROM backhaul_trips WHERE id=?))", suspended);
        String inactive = trip(scenario.carrier(), vehicleBody(), "600", "2.4");
        jdbc.update("UPDATE vehicles SET active=FALSE WHERE id=(SELECT vehicle_id FROM backhaul_trips WHERE id=?)", inactive);
        String expired = trip(scenario.carrier(), vehicleBody(), "600", "2.4");
        jdbc.update("UPDATE backhaul_trips SET departure_at='2026-11-30 00:00:00' WHERE id=?", expired);
        var result = search(scenario.request(), scenario.shipper());
        assertEquals(1, result.candidates().candidates().size());
        var later = tripBody(scenario.vehicle());
        later.put("departureAt", "2026-12-11T01:00:00Z");
        later.put("latestArrivalAt", "2026-12-11T15:00:00Z");
        String overdue = expect(201, call("POST", "/api/v1/trips", later, scenario.carrier())).get("id").asString();
        // Explicit operational-state fixture, not a claim about completing a shipment.
        jdbc.update("UPDATE backhaul_trips SET status='RESERVED',departure_at='2026-11-29 00:00:00',latest_arrival_at='2026-11-30 00:00:00' WHERE id=?", overdue);
        assertEquals(0, search(scenario.request(), scenario.shipper()).candidates().candidates().size());
    }

    @Test void DD08_completedPlannedOverlapUsesSamePredicateAsBookingValidation() throws Exception {
        var scenario = scenario();
        var later = tripBody(scenario.vehicle());
        later.put("departureAt", "2026-12-10T15:00:00Z");
        later.put("latestArrivalAt", "2026-12-10T20:00:00Z");
        String completed = expect(201, call("POST", "/api/v1/trips", later, scenario.carrier())).get("id").asString();
        jdbc.update("UPDATE backhaul_trips SET status='COMPLETED' WHERE id=?", completed);
        assertEquals(1, search(scenario.request(), scenario.shipper()).candidates().candidates().size(), "Adjacent is allowed");
        jdbc.update("UPDATE backhaul_trips SET departure_at='2026-12-10 14:59:59.999999' WHERE id=?", completed);
        assertEquals(0, search(scenario.request(), scenario.shipper()).candidates().candidates().size(), "Completed planned overlap must block");
    }

    @Test void authorizationAndRequestStateAreCheckedBeforeAnySearch() throws Exception {
        var scenario = scenario();
        assertEquals("NOT_FOUND", assertThrows(DomainFailure.class, () -> search(scenario.request(), actor("SHIPPER"))).code());
        assertEquals("FORBIDDEN", assertThrows(DomainFailure.class, () -> search(scenario.request(), scenario.carrier())).code());
        jdbc.update("UPDATE shipment_requests SET status='PENDING_BOOKING' WHERE id=?", scenario.request());
        assertEquals("INVALID_STATE", assertThrows(DomainFailure.class, () -> search(scenario.request(), scenario.shipper())).code());
        jdbc.update("UPDATE shipment_requests SET status='OPEN' WHERE id=?", scenario.request());
        clock.set(Instant.parse("2026-12-10T04:00:00.000001Z"));
        assertEquals("INVALID_STATE", assertThrows(DomainFailure.class, () -> search(scenario.request(), scenario.shipper())).code());
        assertEquals("OPEN", state("shipment_requests", scenario.request()), "Matching must not persist expiry");
    }
}
