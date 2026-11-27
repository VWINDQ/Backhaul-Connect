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

class AccountHttpIT extends HttpIntegrationSupport {
    @Test void AC01_02_registerNormalizesAndRejectsCanonicalDuplicate() throws Exception {
        var session=new MockHttpSession();var result=register(session," Demo@Example.invalid ","CARRIER");assertEquals(201,result.getResponse().getStatus());
        var body=json.readTree(result.getResponse().getContentAsString());assertEquals("demo@example.invalid",body.get("email").asString());
        assertEquals("+66812345678",body.get("phone").asString());assertTrue(body.get("id").isString());assertTrue(body.get("rowVersion").isString());assertNull(body.get("passwordHash"));
        assertEquals(409,register(session,"DEMO@example.invalid","SHIPPER").getResponse().getStatus());
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM users",Integer.class));
        String hash=jdbc.queryForObject("SELECT password_hash FROM users",String.class);assertNotEquals(password,hash);assertTrue(passwords.matches(password,hash));
        mvc.perform(get("/api/v1/me").session(session)).andExpect(status().isUnauthorized());
    }
    @Test void AC01_publicAdminRegistrationForbidden() throws Exception {
        assertEquals(400,register(new MockHttpSession(),"admin@example.invalid","ADMINISTRATOR").getResponse().getStatus());
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM users",Integer.class));
    }
    @Test void AC01_invalidEmailRejectedByBackend() throws Exception {
        assertEquals(400,register(new MockHttpSession(),"not<valid@example.invalid","CARRIER").getResponse().getStatus());
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM users",Integer.class));
    }
    @Test void AC03_04_05_loginRotatesSessionClearsCsrfAndLogoutInvalidates() throws Exception {
        var session=new MockHttpSession();register(session,"carrier@example.invalid","CARRIER");
        assertEquals(401,login(session,"carrier@example.invalid",UUID.randomUUID().toString()).getResponse().getStatus());
        var previous=csrf(session);String oldId=session.getId();assertEquals(200,login(session,"carrier@example.invalid",password).getResponse().getStatus());
        assertNotEquals(oldId,session.getId());mvc.perform(get("/api/v1/me").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/auth/logout").session(session).header(previous.header(),previous.token()).contentType("application/json").content("{}")).andExpect(status().isForbidden());
        var current=csrf(session);mvc.perform(post("/api/v1/auth/logout").session(session).header(current.header(),current.token()).contentType("application/json").content("{}")).andExpect(status().isNoContent());
        assertTrue(session.isInvalid());mvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized());
    }
    @Test void AC06_wrongRoleAndMissingCsrfDeniedBeforeMutation() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType("application/json").content("{}")).andExpect(status().isForbidden());
        var session=new MockHttpSession();register(session,"shipper@example.invalid","SHIPPER");login(session,"shipper@example.invalid",password);
        var token=csrf(session);mvc.perform(post("/api/v1/trips").session(session).header(token.header(),token.token()).contentType("application/json").content("{}")).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/admin/users").session(session)).andExpect(status().isForbidden());
        assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM backhaul_trips",Integer.class));
    }
    @Test void AC11_profileVersionAndStrictFieldsEnforced() throws Exception {
        var session=new MockHttpSession();var created=register(session,"profile@example.invalid","SHIPPER");login(session,"profile@example.invalid",password);
        String version=json.readTree(created.getResponse().getContentAsString()).get("rowVersion").asString();var token=csrf(session);
        var updated=mvc.perform(patch("/api/v1/me").session(session).header(token.header(),token.token()).contentType("application/json").content(json.writeValueAsString(Map.of("name","Updated synthetic","rowVersion",version))))
                .andExpect(status().isOk()).andReturn();
        assertEquals("Updated synthetic",json.readTree(updated.getResponse().getContentAsString()).get("name").asString());
        mvc.perform(patch("/api/v1/me").session(session).header(token.header(),token.token()).contentType("application/json").content(json.writeValueAsString(Map.of("name","Stale","rowVersion",version)))).andExpect(status().isConflict());
        mvc.perform(patch("/api/v1/me").session(session).header(token.header(),token.token()).contentType("application/json").content(json.writeValueAsString(Map.of("role","ADMINISTRATOR","rowVersion","1")))).andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/me").session(session).header(token.header(),token.token()).contentType("application/json").content(json.writeValueAsString(Map.of("name","Numeric version","rowVersion",1)))).andExpect(status().isBadRequest());
        var nullPhone=new HashMap<String,Object>();nullPhone.put("phone",null);nullPhone.put("rowVersion","1");
        mvc.perform(patch("/api/v1/me").session(session).header(token.header(),token.token()).contentType("application/json").content(json.writeValueAsString(nullPhone))).andExpect(status().isBadRequest());
    }
    @Test void DT18_suspensionInvalidatesExistingSessionAndRejectsLogin() throws Exception {
        var session=new MockHttpSession();register(session,"suspend@example.invalid","CARRIER");login(session,"suspend@example.invalid",password);
        jdbc.update("UPDATE users SET status='SUSPENDED',row_version=row_version+1 WHERE email=?","suspend@example.invalid");
        mvc.perform(get("/api/v1/me").session(session)).andExpect(status().isUnauthorized());assertTrue(session.isInvalid());
        assertEquals(401,login(new MockHttpSession(),"suspend@example.invalid",password).getResponse().getStatus());
    }
    @Test void NFR11_15_errorShapeContainsTraceWithoutSecrets() throws Exception {
        var response=mvc.perform(get("/api/v1/me")).andExpect(status().isUnauthorized()).andReturn().getResponse();
        var body=json.readTree(response.getContentAsString());assertEquals(response.getHeader("X-Trace-Id"),body.get("traceId").asString());
        assertTrue(body.get("fieldErrors").isArray());assertFalse(response.getContentAsString().contains("stackTrace"));assertEquals("no-store",response.getHeader("Cache-Control"));
    }
    @Test void NFR06_07_realHttpCsrfSessionCookieIsHttpOnlyAndSameSite() throws Exception {
        var client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();
        var result=client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/v1/auth/csrf")).GET().build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200,result.statusCode());String cookie=result.headers().firstValue("set-cookie").orElseThrow().toLowerCase(Locale.ROOT);
        assertTrue(cookie.contains("httponly"));assertTrue(cookie.contains("samesite=lax"));
        var health=client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/v1/health")).GET().build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200,health.statusCode());assertEquals("UP",json.readTree(health.body()).get("status").asString());
    }
    @Test void currentRoleMismatchInvalidatesStaleSession() throws Exception {
        var session=new MockHttpSession();register(session,"role-change@example.invalid","CARRIER");login(session,"role-change@example.invalid",password);
        // Infrastructure corruption/stale-session defense, not a public role-change capability.
        jdbc.update("UPDATE users SET role='SHIPPER',row_version=row_version+1 WHERE email=?","role-change@example.invalid");
        mvc.perform(get("/api/v1/me").session(session)).andExpect(status().isUnauthorized());assertTrue(session.isInvalid());
    }

}
