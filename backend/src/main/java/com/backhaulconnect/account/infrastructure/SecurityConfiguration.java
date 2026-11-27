package com.backhaulconnect.account.infrastructure;

import com.backhaulconnect.account.application.PasswordHasher;
import com.backhaulconnect.account.domain.AccountRepository;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.web.ApiErrors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Configuration
public class SecurityConfiguration {
    @Bean SecurityContextRepository securityContexts() { return new HttpSessionSecurityContextRepository(); }
    @Bean CsrfTokenRepository csrfTokens() { return new HttpSessionCsrfTokenRepository(); }
    @Bean AuthenticationManager authenticationManager(AccountRepository accounts,PasswordHasher passwords) {
        String dummyHash=passwords.hash(UUID.randomUUID().toString());
        return authentication -> {
            String email;
            try {email=Checks.email(authentication.getName());} catch(RuntimeException invalid) {throw new BadCredentialsException("Invalid credentials");}
            var user=accounts.findByEmail(email);
            String raw=authentication.getCredentials() instanceof String value?value:"";
            boolean valid=raw.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72 && passwords.matches(raw,user.isPresent()?user.get().passwordHash():dummyHash);
            if(user.isEmpty() || !user.get().isActive() || !valid) throw new BadCredentialsException("Invalid credentials");
            return UsernamePasswordAuthenticationToken.authenticated(email,null,List.of(new SimpleGrantedAuthority("ROLE_"+user.get().role().name())));
        };
    }
    @Bean SecurityFilterChain security(HttpSecurity http,AuthenticationManager manager,SecurityContextRepository contexts,
            CsrfTokenRepository csrf,AccountRepository accounts,ApiErrors errors,Clock clock,
            @Value("${backhaul.rate-limit.auth-per-minute:60}") int authLimit) throws Exception {
        http.authenticationManager(manager).securityContext(context->context.securityContextRepository(contexts).requireExplicitSave(true))
            .csrf(config->config.csrfTokenRepository(csrf))
            .formLogin(config->config.disable()).httpBasic(config->config.disable()).logout(config->config.disable())
            .requestCache(config->config.disable())
            .exceptionHandling(config->config.authenticationEntryPoint((request,response,failure)->errors.send(response,"UNAUTHENTICATED","Authentication required"))
                    .accessDeniedHandler((request,response,failure)->errors.send(response,"FORBIDDEN","Operation not allowed or CSRF token invalid")))
            .authorizeHttpRequests(auth->auth
                .requestMatchers(HttpMethod.GET,"/api/v1/auth/csrf","/api/v1/health").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/v1/auth/register","/api/v1/auth/login").anonymous()
                .requestMatchers("/api/v1/admin/**").hasRole("ADMINISTRATOR")
                .requestMatchers("/api/v1/vehicles/**","/api/v1/trips/**").hasRole("CARRIER")
                .requestMatchers("/api/v1/requests/**").hasRole("SHIPPER")
                .requestMatchers(HttpMethod.POST,"/api/v1/bookings/*/accept","/api/v1/bookings/*/reject","/api/v1/bookings/*/pickup","/api/v1/bookings/*/start-delivery","/api/v1/bookings/*/deliver").hasRole("CARRIER")
                .requestMatchers("/api/v1/bookings/**","/api/v1/impact/**").hasAnyRole("CARRIER","SHIPPER")
                .anyRequest().authenticated())
            .addFilterBefore(new AuthRateLimitFilter(authLimit,clock,errors),CsrfFilter.class)
            .addFilterBefore(new ActiveAccountFilter(accounts,errors),AuthorizationFilter.class);
        return http.build();
    }
}
