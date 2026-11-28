package com.backhaulconnect;

import com.backhaulconnect.account.application.PasswordHasher;
import com.backhaulconnect.shared.web.TraceFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;
import java.net.*;
import java.net.http.*;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

abstract class HttpIntegrationSupport extends SharedMySqlIT {
    @Autowired WebApplicationContext context;
    @Autowired TraceFilter trace;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordHasher passwords;
    @Autowired TestClock clock;
    @Autowired RoutingDouble routing;
    @Autowired FaultingBookingRepository bookingFaults;
    @Value("${local.server.port}") int port;
    MockMvc mvc;
    String password;
    @BeforeEach void reset() {
        clock.set(Instant.parse("2026-12-01T00:00:00Z"));routing.reset();bookingFaults.failAccept.set(false);
        for(String table:new String[]{"impact_baselines","booking_status_events","bookings","shipment_requests","backhaul_trips","vehicle_cargo_categories","vehicles","users"}) jdbc.update("DELETE FROM "+table);
        mvc=MockMvcBuilders.webAppContextSetup(context).addFilters(trace).apply(springSecurity()).build();
        password=UUID.randomUUID().toString();
    }
    record Csrf(String header,String token) {
        @Override public String toString() { return "Csrf[redacted]"; }
    }
    Csrf csrf(MockHttpSession session) throws Exception {
        var response=mvc.perform(get("/api/v1/auth/csrf").session(session)).andExpect(status().isOk()).andReturn();
        var body=json.readTree(response.getResponse().getContentAsString());return new Csrf(body.get("headerName").asString(),body.get("token").asString());
    }
    MvcResult register(MockHttpSession session,String email,String role) throws Exception {
        var token=csrf(session);return mvc.perform(post("/api/v1/auth/register").session(session).header(token.header(),token.token()).contentType("application/json")
                .content(json.writeValueAsString(Map.of("name","Synthetic user","email",email,"phone","081-234-5678","password",password,"role",role)))).andReturn();
    }
    MvcResult login(MockHttpSession session,String email,String value) throws Exception {
        var token=csrf(session);return mvc.perform(post("/api/v1/auth/login").session(session).header(token.header(),token.token()).contentType("application/json")
                .content(json.writeValueAsString(Map.of("email",email,"password",value)))).andReturn();
    }
}
