package com.backhaulconnect;

import jakarta.servlet.http.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.Supplier;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.*;
import org.springframework.test.util.ReflectionTestUtils;

/** Test-only observer/interleaving gate. Delegates every real repository/filter decision unchanged. */
final class CsrfRaceProbe implements CsrfTokenRepository, BeanPostProcessor {
    record Denial(String exceptionType, boolean authenticated, List<String> authorities) {}
    private final Supplier<CsrfTokenRepository> repository;
    private volatile CyclicBarrier missingReads;
    private volatile CyclicBarrier completedSaves;
    private final AtomicInteger absentLoads = new AtomicInteger();
    private final AtomicInteger generations = new AtomicInteger();
    private final AtomicReference<String> firstGenerated = new AtomicReference<>();
    private final AtomicBoolean differentRawTokens = new AtomicBoolean();
    private final Map<String,Denial> denials = new ConcurrentHashMap<>();

    CsrfRaceProbe(Supplier<CsrfTokenRepository> repository) { this.repository = repository; }
    void reset() {
        missingReads = null;completedSaves = null;absentLoads.set(0);generations.set(0);firstGenerated.set(null);
        differentRawTokens.set(false);denials.clear();
    }
    void forceBothInitialReadsAbsent() { missingReads = new CyclicBarrier(2);completedSaves = new CyclicBarrier(2); }
    Map<String,Object> statistics() {
        return Map.of("absentLoads",absentLoads.get(),"generatedRawTokens",generations.get(),
                "distinctRawTokensGenerated",differentRawTokens.get());
    }
    Denial denial(String traceId) { return denials.get(traceId); }
    private boolean csrfGet(HttpServletRequest request) {
        return request.getMethod().equals("GET") && request.getRequestURI().equals("/api/v1/auth/csrf");
    }
    @Override public CsrfToken loadToken(HttpServletRequest request) {
        var token = repository.get().loadToken(request);
        var barrier = missingReads;
        if (token == null && csrfGet(request)) {
            absentLoads.incrementAndGet();
            if (barrier != null) rendezvous(barrier);
        }
        return token;
    }
    @Override public CsrfToken generateToken(HttpServletRequest request) {
        var token = repository.get().generateToken(request);
        generations.incrementAndGet();
        String previous = firstGenerated.compareAndExchange(null,token.getToken());
        if (previous != null && !previous.equals(token.getToken())) differentRawTokens.set(true);
        return token;
    }
    @Override public void saveToken(CsrfToken token,HttpServletRequest request,HttpServletResponse response) {
        repository.get().saveToken(token,request,response);
        // Finish both first-token saves before either GET returns; POSTs see the last stored token.
        var barrier = completedSaves;
        if (token != null && csrfGet(request) && barrier != null) rendezvous(barrier);
    }
    private void rendezvous(CyclicBarrier barrier) {
        try { barrier.await(10,TimeUnit.SECONDS); }
        catch (InterruptedException interrupted) { Thread.currentThread().interrupt();throw new IllegalStateException("CSRF probe interrupted",interrupted); }
        catch (BrokenBarrierException | TimeoutException failure) { throw new IllegalStateException("CSRF probe rendezvous failed",failure); }
    }
    @Override public Object postProcessAfterInitialization(Object bean,String name) {
        if (bean instanceof SecurityFilterChain chain) for (var filter : chain.getFilters()) if (filter instanceof CsrfFilter csrf) {
            var actual = (AccessDeniedHandler)ReflectionTestUtils.getField(csrf,"accessDeniedHandler");
            Objects.requireNonNull(actual);
            csrf.setAccessDeniedHandler((request,response,failure) -> {
                var auth = SecurityContextHolder.getContext().getAuthentication();
                denials.put(response.getHeader("X-Trace-Id"),new Denial(failure.getClass().getSimpleName(),
                        auth != null && auth.isAuthenticated(),auth == null ? List.of() : auth.getAuthorities().stream().map(Object::toString).toList()));
                actual.handle(request,response,failure);
            });
        }
        return bean;
    }
    @Override public String toString() { return "CsrfRaceProbe[no sensitive values]"; }
}
