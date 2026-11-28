package com.backhaulconnect;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.shared.application.DomainWrites;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.mock.web.*;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.test.web.servlet.MvcResult;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** AC-03/FR-48/BR-54 supplemental security diagnostics; no change to approved acceptance criteria. */
@Import(CsrfInitializationRaceIT.ProbeConfiguration.class)
class CsrfInitializationRaceIT extends CoreHttpSupport {
    @TestConfiguration static class ProbeConfiguration {
        @Bean @Primary static CsrfRaceProbe csrfProbe(@Qualifier("csrfTokens") ObjectProvider<CsrfTokenRepository> actual) {
            // Resolve only during requests, after all production beans/post-processors are ready.
            return new CsrfRaceProbe(actual::getObject);
        }
    }
    @Autowired CsrfRaceProbe probe;
    @BeforeEach void resetProbe() { probe.reset(); }
    record Administrator(String id,String email) {}
    private Administrator administrator() {
        String email = UUID.randomUUID()+"@example.invalid";
        String hash = passwords.hash(password);
        var user = context.getBean(DomainWrites.class).execute(() -> context.getBean(AccountRepository.class).save(User.restore(null,
                "Synthetic CSRF diagnostic administrator",email,"+66812345678",hash,AccountStatus.ACTIVE,0,Role.ADMINISTRATOR)));
        return new Administrator(user.id().toString(),email);
    }
    private String suspend(Administrator target) { return "/api/v1/admin/users/"+target.id()+"/suspend"; }
    private long suspended() { return jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE status='SUSPENDED'",Long.class); }
    private <T> List<T> concurrent(Callable<T> a,Callable<T> b) throws Exception {
        var ready = new CountDownLatch(2);var start = new CountDownLatch(1);
        try(var executor=Executors.newVirtualThreadPerTaskExecutor()) {
            var first=executor.submit(()->{ready.countDown();assertTrue(start.await(10,TimeUnit.SECONDS));return a.call();});
            var second=executor.submit(()->{ready.countDown();assertTrue(start.await(10,TimeUnit.SECONDS));return b.call();});
            assertTrue(ready.await(10,TimeUnit.SECONDS));start.countDown();
            return List.of(first.get(15,TimeUnit.SECONDS),second.get(15,TimeUnit.SECONDS));
        }
    }
    private MvcResult mockPost(String path,MockHttpSession session,Csrf token) throws Exception {
        return mvc.perform(post(path).session(session).header(token.header(),token.token()).contentType("application/json").content("{}")).andReturn();
    }
    private Map<String,Object> safe(int status,String body,String trace,String mvcException) {
        var output=new LinkedHashMap<String,Object>();output.put("httpStatus",status);output.put("traceId",trace);output.put("mvcExceptionType",mvcException);
        var parsed=json.readTree(body);var allowed=new LinkedHashMap<String,Object>();
        for(String field:List.of("code","message","fieldErrors","traceId","status","role","rowVersion"))
            if(parsed.has(field))allowed.put(field,parsed.get(field));
        output.put("responseBodyAllowlist",allowed);
        var denial=probe.denial(trace);output.put("securityDenial",denial);
        return output;
    }
    private void evidence(String name,boolean forced,List<Map<String,Object>> outcomes) throws Exception {
        var directory=Path.of("target/csrf-incident");Files.createDirectories(directory);
        Files.writeString(directory.resolve(name+".json"),json.writerWithDefaultPrettyPrinter().writeValueAsString(Map.of(
                "scope","Actual MySQL and unchanged real Spring Security; test-only repository load rendezvous/denial observer; no token/session/password values",
                "forcedMissingLoadInterleaving",forced,"repository",probe.statistics(),"outcomes",outcomes,"suspendedCount",suspended())));
    }
    private Map<String,Object> safe(MvcResult result) throws Exception {
        return safe(result.getResponse().getStatus(),result.getResponse().getContentAsString(),result.getResponse().getHeader("X-Trace-Id"),
                result.getResolvedException()==null?null:result.getResolvedException().getClass().getSimpleName());
    }
    private void mockScenario(boolean initialize) throws Exception {
        var actor=administrator();var a=administrator();var b=administrator();var session=new MockHttpSession();
        expect(200,login(session,actor.email(),password));
        var request=new MockHttpServletRequest();request.setSession(session);
        assertNull(context.getBean("csrfTokens",CsrfTokenRepository.class).loadToken(request),"Login clears the old repository token");
        probe.reset();
        if(initialize)csrf(session);else probe.forceBothInitialReadsAbsent();
        // Same original helper sequence: each worker obtains a token immediately before POST.
        var responses=concurrent(()->mockPost(suspend(a),session,csrf(session)),()->mockPost(suspend(b),session,csrf(session)));
        var safe=new ArrayList<Map<String,Object>>();for(var response:responses)safe.add(safe(response));
        evidence(initialize?"initialized-mock-session":"raced-mock-session",!initialize,safe);
        var statuses=responses.stream().map(r->r.getResponse().getStatus()).sorted().toList();
        assertEquals(initialize?List.of(200,200):List.of(200,403),statuses,safe.toString());
        assertEquals(initialize?2:1,suspended());
        assertEquals(initialize?1:2,probe.statistics().get("generatedRawTokens"));
        if(!initialize)assertInvalidCsrfDenial(safe);
    }
    private void assertInvalidCsrfDenial(List<Map<String,Object>> outcomes) {
        var denial=outcomes.stream().filter(o->o.get("httpStatus").equals(403)).map(o->(CsrfRaceProbe.Denial)o.get("securityDenial")).findFirst().orElseThrow();
        assertEquals("InvalidCsrfTokenException",denial.exceptionType());assertTrue(denial.authenticated());
        assertEquals(List.of("ROLE_ADMINISTRATOR"),denial.authorities());
        assertEquals(true,probe.statistics().get("distinctRawTokensGenerated"));
    }
    private HttpResponse<String> http(HttpClient client,String method,String path,String body,Csrf csrf) throws Exception {
        var builder=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).timeout(java.time.Duration.ofSeconds(15));
        if(csrf!=null)builder.header(csrf.header(),csrf.token());
        builder.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body));
        if(body!=null)builder.header("Content-Type","application/json");
        return client.send(builder.build(),HttpResponse.BodyHandlers.ofString());
    }
    private Csrf httpCsrf(HttpClient client) throws Exception {
        var response=http(client,"GET","/api/v1/auth/csrf",null,null);assertEquals(200,response.statusCode());
        var body=json.readTree(response.body());return new Csrf(body.get("headerName").asString(),body.get("token").asString());
    }
    private void realScenario(boolean initialize) throws Exception {
        var actor=administrator();var a=administrator();var b=administrator();
        try(var client=HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).followRedirects(HttpClient.Redirect.NEVER).build()) {
            var beforeLogin=httpCsrf(client);
            var login=http(client,"POST","/api/v1/auth/login",json.writeValueAsString(Map.of("email",actor.email(),"password",password)),beforeLogin);
            assertEquals(200,login.statusCode());probe.reset();
            if(initialize)httpCsrf(client);else probe.forceBothInitialReadsAbsent();
            var responses=concurrent(()->http(client,"POST",suspend(a),"{}",httpCsrf(client)),()->http(client,"POST",suspend(b),"{}",httpCsrf(client)));
            var safe=new ArrayList<Map<String,Object>>();for(var response:responses)safe.add(safe(response.statusCode(),response.body(),response.headers().firstValue("X-Trace-Id").orElseThrow(),null));
            evidence(initialize?"initialized-real-tomcat-session":"raced-real-tomcat-session",!initialize,safe);
            assertEquals(initialize?List.of(200,200):List.of(200,403),responses.stream().map(HttpResponse::statusCode).sorted().toList(),safe.toString());
            assertEquals(initialize?2:1,suspended());
            assertEquals(initialize?1:2,probe.statistics().get("generatedRawTokens"));
            if(!initialize)assertInvalidCsrfDenial(safe);
        }
    }
    @Test void concurrentFirstCsrfReadsReproduceInvalidToken403WithSharedMockSession() throws Exception {mockScenario(false);}
    @Test void concurrentFirstCsrfReadsAlsoReproduce403WithRealTomcatSession() throws Exception {realScenario(false);}
    @Test void initializedMockSessionSupportsConcurrentTokenReadsAndSuspensions() throws Exception {mockScenario(true);}
    @Test void initializedRealTomcatSessionSupportsConcurrentTokenReadsAndSuspensions() throws Exception {realScenario(true);}
    @Test void missingAndInvalidCsrfRemain403AndNeverReachAdministratorMutation() throws Exception {
        var actor=administrator();var target=administrator();var session=new MockHttpSession();expect(200,login(session,actor.email(),password));probe.reset();
        var missing=mvc.perform(post(suspend(target)).session(session).contentType("application/json").content("{}")).andReturn();
        expect(403,missing);
        var valid=csrf(session);
        var invalid=mockPost(suspend(target),session,new Csrf(valid.header(),"synthetic-invalid-value"));expect(403,invalid);
        assertEquals("MissingCsrfTokenException",probe.denial(missing.getResponse().getHeader("X-Trace-Id")).exceptionType());
        assertEquals("InvalidCsrfTokenException",probe.denial(invalid.getResponse().getHeader("X-Trace-Id")).exceptionType());
        assertEquals(0,suspended());evidence("negative-controls",false,List.of(safe(missing),safe(invalid)));
    }
}
