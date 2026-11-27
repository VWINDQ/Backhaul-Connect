package com.backhaulconnect.account.infrastructure;

import com.backhaulconnect.shared.web.ApiErrors;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;

final class AuthRateLimitFilter extends OncePerRequestFilter {
    private record Window(long minute,int count) {}
    private final ConcurrentHashMap<String,Window> windows=new ConcurrentHashMap<>();
    private final int limit;
    private final Clock clock;
    private final ApiErrors errors;
    AuthRateLimitFilter(int limit,Clock clock,ApiErrors errors) {this.limit=limit;this.clock=clock;this.errors=errors;}
    protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        if(request.getMethod().equals("POST") && (request.getRequestURI().equals("/api/v1/auth/login") || request.getRequestURI().equals("/api/v1/auth/register"))) {
            long minute=clock.instant().getEpochSecond()/60;
            if(windows.size()>10000) windows.entrySet().removeIf(entry->entry.getValue().minute()!=minute);
            if(windows.size()>10000) {errors.send(response,"RATE_LIMITED","Please retry later");return;}
            var window=windows.compute(request.getRemoteAddr(),(key,old)->old==null || old.minute()!=minute ? new Window(minute,1) : new Window(minute,old.count()+1));
            if(window.count()>limit) {response.setHeader("Retry-After","60");errors.send(response,"RATE_LIMITED","Please retry later");return;}
        }
        chain.doFilter(request,response);
    }
}
