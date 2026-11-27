package com.backhaulconnect.account.domain;
import java.util.Optional;
public interface AccountRepository {
    Optional<User> findByEmail(String email);
    Optional<User> findById(long id);
    User save(User user);
}
