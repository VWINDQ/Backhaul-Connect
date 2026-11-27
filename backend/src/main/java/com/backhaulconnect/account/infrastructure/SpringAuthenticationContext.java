package com.backhaulconnect.account.infrastructure;
import com.backhaulconnect.account.application.AuthenticationContext;
import com.backhaulconnect.shared.domain.DomainFailure;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
@Component
public final class SpringAuthenticationContext implements AuthenticationContext {
    public String currentSubject() {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth==null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken)
            throw new DomainFailure("UNAUTHENTICATED","Authentication required");
        return auth.getName();
    }
}
