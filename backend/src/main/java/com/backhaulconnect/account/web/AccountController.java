package com.backhaulconnect.account.web;

import com.backhaulconnect.account.application.AccountService;
import com.backhaulconnect.account.domain.User;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.web.Input;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public final class AccountController {
    public record UserView(String id,String name,String email,String phone,String role,String status,String rowVersion) {
        static UserView of(User user) {return new UserView(user.id().toString(),user.name(),user.email(),user.phone(),user.role().name(),user.status().name(),Long.toString(user.rowVersion()));}
    }
    private final AccountService service;
    private final AuthenticationManager authentication;
    private final SecurityContextRepository contexts;
    private final CsrfTokenRepository csrf;
    public AccountController(AccountService service,AuthenticationManager authentication,SecurityContextRepository contexts,CsrfTokenRepository csrf) {
        this.service=service;this.authentication=authentication;this.contexts=contexts;this.csrf=csrf;
    }
    @GetMapping("/auth/csrf") public Map<String,String> csrf(HttpServletRequest request) {
        var token=(CsrfToken)request.getAttribute(CsrfToken.class.getName());
        return Map.of("token",token.getToken(),"headerName",token.getHeaderName());
    }
    @GetMapping("/health") public Map<String,String> health() {return Map.of("status","UP");}
    @PostMapping("/auth/register") public ResponseEntity<UserView> register(@RequestBody Map<String,Object> body) {
        var input=new Input(body,"name","email","password","phone","role");
        var user=service.register(input.text("name"),input.text("email"),input.text("phone"),input.text("password"),input.text("role"));
        return ResponseEntity.created(URI.create("/api/v1/me")).body(UserView.of(user));
    }
    @PostMapping("/auth/login") public UserView login(@RequestBody Map<String,Object> body,HttpServletRequest request,HttpServletResponse response) {
        var input=new Input(body,"email","password");
        var result=authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(input.text("email"),input.text("password")));
        if(request.getSession(false)!=null) request.changeSessionId();
        var context=SecurityContextHolder.createEmptyContext();context.setAuthentication(result);SecurityContextHolder.setContext(context);
        contexts.saveContext(context,request,response);csrf.saveToken(null,request,response);
        return UserView.of(service.me());
    }
    @PostMapping("/auth/logout") public ResponseEntity<Void> logout(@RequestBody Map<String,Object> body,HttpServletRequest request,HttpServletResponse response) {
        new Input(body);
        var session=request.getSession(false);if(session!=null)session.invalidate();
        SecurityContextHolder.clearContext();
        contexts.saveContext(SecurityContextHolder.createEmptyContext(),request,response);
        var cookie=new jakarta.servlet.http.Cookie("JSESSIONID","");cookie.setMaxAge(0);cookie.setPath("/");cookie.setHttpOnly(true);cookie.setSecure(request.isSecure());cookie.setAttribute("SameSite","Lax");response.addCookie(cookie);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/me") public UserView me() {return UserView.of(service.me());}
    @PatchMapping("/me") public UserView profile(@RequestBody Map<String,Object> body) {
        var input=new Input(body,"name","phone","rowVersion");input.requireEdit("name","phone");
        return UserView.of(service.updateProfile(input.optionalText("name"),input.optionalText("phone"),Checks.identifier(input.text("rowVersion"),"rowVersion",true)));
    }
}
