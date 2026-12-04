package com.backhaulconnect;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.shared.application.DomainWrites;
import java.util.*;
import java.util.concurrent.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import static org.junit.jupiter.api.Assertions.*;

/** Additional authorized BR-54/FR-48 safety coverage; preserves every original test. */
class AdminSafetyHttpIT extends CoreHttpSupport {
    record Administrator(MockHttpSession session, String id) {}

    private Administrator administrator() throws Exception {
        if (password == null) password = UUID.randomUUID().toString();
        String email = UUID.randomUUID() + "@example.invalid";
        String hash = passwords.hash(password);
        var accounts = context.getBean(AccountRepository.class);
        var user = context.getBean(DomainWrites.class).execute(() -> accounts.save(User.restore(null,
                "Synthetic safety administrator", email, "+66812345678", hash, AccountStatus.ACTIVE, 0, Role.ADMINISTRATOR)));
        var session = new MockHttpSession();
        expect(200, login(session, email, password));
        return new Administrator(session, user.id().toString());
    }

    private String suspend(String id) { return "/api/v1/admin/users/" + id + "/suspend"; }
    private long activeAdministrators() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role='ADMINISTRATOR' AND status='ACTIVE'", Long.class);
    }

    @Test void lastActiveAdministratorCannotSuspendAndDeniedCommandChangesNothing() throws Exception {
        var admin = administrator();
        var before = jdbc.queryForMap("SELECT status,row_version,updated_at FROM users WHERE id=?", admin.id());
        var denied = expect(409, call("POST", suspend(admin.id()), Map.of("rowVersion", "0"), admin.session()));
        assertEquals("INVALID_STATE", denied.get("code").asString());
        assertTrue(denied.get("message").asString().contains("last active administrator"));
        assertEquals(before, jdbc.queryForMap("SELECT status,row_version,updated_at FROM users WHERE id=?", admin.id()));
        assertEquals(1, activeAdministrators());
        expect(200, call("GET", "/api/v1/admin/users", null, admin.session()));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM booking_status_events", Integer.class));
    }

    @Test void selfSuspensionIsDeniedEvenWithAnotherActiveAdministrator() throws Exception {
        var first = administrator();
        administrator();
        var denied = expect(409, call("POST", suspend(first.id()), Map.of(), first.session()));
        assertEquals("INVALID_STATE", denied.get("code").asString());
        assertTrue(denied.get("message").asString().contains("own accounts"));
        assertEquals(2, activeAdministrators());
        assertEquals(0, jdbc.queryForObject("SELECT row_version FROM users WHERE id=?", Integer.class, first.id()));
    }

    @Test void anotherAdministratorCanBeSuspendedAndReactivatedWithoutRemovingTheActor() throws Exception {
        var first = administrator();var second = administrator();
        expect(200, call("POST", suspend(second.id()), Map.of(), first.session()));
        assertEquals(1, activeAdministrators());
        expect(401, call("GET", "/api/v1/admin/users", null, second.session()));
        assertTrue(second.session().isInvalid());
        expect(200, call("POST", "/api/v1/admin/users/" + second.id() + "/reactivate", Map.of("rowVersion", "1"), first.session()));
        assertEquals(2, activeAdministrators());
    }

    @Test void concurrentCrossSuspensionsLeaveExactlyOneActiveAdministrator() throws Exception {
        var first = administrator();var second = administrator();
        var firstToken = csrf(first.session());var secondToken = csrf(second.session());
        var ready = new CountDownLatch(2);var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = executor.submit(() -> {
                ready.countDown();
                assertTrue(start.await(10, TimeUnit.SECONDS));
                return callWithCsrf("POST", suspend(second.id()), Map.of(), first.session(), firstToken).getResponse().getStatus();
            });
            var b = executor.submit(() -> {
                ready.countDown();
                assertTrue(start.await(10, TimeUnit.SECONDS));
                return callWithCsrf("POST", suspend(first.id()), Map.of(), second.session(), secondToken).getResponse().getStatus();
            });
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            var statuses = new ArrayList<>(List.of(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS)));
            Collections.sort(statuses);
            assertEquals(List.of(200, 401), statuses);
            assertEquals(1, activeAdministrators());
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE status='SUSPENDED'", Integer.class));
        }
    }

    @Test void concurrentSuspensionsOfTwoOtherAdministratorsPreserveTheRemainingActor() throws Exception {
        var first = administrator();var second = administrator();var third = administrator();
        // Login clears CSRF. Complete first-token creation before either concurrent POST starts.
        var token = csrf(first.session());
        var ready = new CountDownLatch(2);var start = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var a = executor.submit(() -> {
                ready.countDown();
                assertTrue(start.await(10, TimeUnit.SECONDS));
                return callWithCsrf("POST", suspend(second.id()), Map.of(), first.session(), token);
            });
            var b = executor.submit(() -> {
                ready.countDown();
                assertTrue(start.await(10, TimeUnit.SECONDS));
                return callWithCsrf("POST", suspend(third.id()), Map.of(), first.session(), token);
            });
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            var firstResponse = a.get(10, TimeUnit.SECONDS);var secondResponse = b.get(10, TimeUnit.SECONDS);
            var responses = List.of(sanitizedResponse(firstResponse),sanitizedResponse(secondResponse));
            var evidence = Path.of("target/admin-safety-concurrent-outcomes.json");
            Files.writeString(evidence,json.writerWithDefaultPrettyPrinter().writeValueAsString(responses));
            assertEquals(200, firstResponse.getResponse().getStatus(),responses.toString());
            assertEquals(200, secondResponse.getResponse().getStatus(),responses.toString());
            assertEquals("SUSPENDED", jdbc.queryForObject("SELECT status FROM users WHERE id=?",String.class,second.id()));
            assertEquals("SUSPENDED", jdbc.queryForObject("SELECT status FROM users WHERE id=?",String.class,third.id()));
            assertEquals("ACTIVE", jdbc.queryForObject("SELECT status FROM users WHERE id=?",String.class,first.id()));
            assertEquals(1, activeAdministrators());
            expect(409, call("POST", suspend(first.id()), Map.of(), first.session()));
            assertEquals(1, activeAdministrators());
        }
    }
}
