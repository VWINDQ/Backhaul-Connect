package com.backhaulconnect.account.infrastructure;
import com.backhaulconnect.account.application.PasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
@Component
public final class BCryptHasher implements PasswordHasher {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);
    public String hash(String password) { return encoder.encode(password); }
    public boolean matches(String password,String hash) { return encoder.matches(password,hash); }
}
