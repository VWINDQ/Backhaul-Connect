package com.backhaulconnect.account.infrastructure.persistence;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shared.domain.DomainFailure;
import org.springframework.stereotype.Repository;
import java.time.Clock;
import java.util.Optional;

@Repository
public class JpaAccountRepository implements AccountRepository {
    private final UserJpaRepository repository;
    private final Clock clock;
    public JpaAccountRepository(UserJpaRepository repository, Clock clock) { this.repository=repository; this.clock=clock; }
    @Override public Optional<User> findByEmail(String email) { return repository.findByEmail(email).map(this::domain); }
    @Override public java.util.List<User> findByIds(java.util.Collection<Long> ids) {return repository.findAllById(ids).stream().map(this::domain).toList();}
    @Override public Optional<User> findById(long id) { return repository.findById(id).map(this::domain); }
    @Override public User save(User user) {
        UserJpaEntity entity = user.id() == null ? new UserJpaEntity() : repository.findById(user.id())
                .orElseThrow(() -> new DomainFailure("NOT_FOUND", "Resource not found"));
        if (user.id() != null) Checks.version(user.rowVersion(), entity.rowVersion);
        var now = Checks.now(clock);
        if (entity.id == null) entity.createdAt = now;
        entity.name=user.name(); entity.email=user.email(); entity.phone=user.phone(); entity.passwordHash=user.passwordHash();
        entity.role=user.role().name(); entity.status=user.status().name(); entity.updatedAt=now;
        return domain(repository.saveAndFlush(entity));
    }
    private User domain(UserJpaEntity entity) {
        return User.restore(entity.id,entity.name,entity.email,entity.phone,entity.passwordHash,
                AccountStatus.valueOf(entity.status),entity.rowVersion,Role.valueOf(entity.role));
    }
}
