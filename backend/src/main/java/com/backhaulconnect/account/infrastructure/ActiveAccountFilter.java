package com.backhaulconnect.account.infrastructure;

import com.backhaulconnect.account.domain.AccountRepository;
import com.backhaulconnect.shared.web.ApiErrors;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

final class ActiveAccountFilter extends OncePerRequestFilter {
    private final AccountRepository accounts;
    private final ApiErrors errors;
    ActiveAccountFilter(AccountRepository accounts,ApiErrors errors) {this.accounts=accounts;this.errors=errors;}
    protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        var authentication=SecurityContextHolder.getContext().getAuthentication();
        if(authentication!=null && authentication.isAuthenticated() && !(authentication instanceof AnonymousAuthenticationToken)) {
            var user=accounts.findByEmail(authentication.getName());
            if(user.isEmpty() || !user.get().isActive() || authentication.getAuthorities().stream()
                    .noneMatch(authority -> authority.getAuthority().equals("ROLE_"+user.get().role().name()))) {
                var session=request.getSession(false); if(session!=null) session.invalidate();
                SecurityContextHolder.clearContext(); errors.send(response,"UNAUTHENTICATED","Authentication required"); return;
            }
        }
        chain.doFilter(request,response);
    }
}
