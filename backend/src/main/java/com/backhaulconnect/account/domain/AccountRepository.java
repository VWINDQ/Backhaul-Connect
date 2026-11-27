package com.backhaulconnect.account.domain;
import java.util.Optional;
public interface AccountRepository {
    Optional<User> findByEmail(String email);
    Optional<User> findById(long id);
    java.util.List<User> findByIds(java.util.Collection<Long> ids);
    User save(User user);
}
