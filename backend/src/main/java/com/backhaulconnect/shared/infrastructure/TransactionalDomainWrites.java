package com.backhaulconnect.shared.infrastructure;

import com.backhaulconnect.shared.application.DomainWrites;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Shared transaction boundary used with the configured JPA transaction manager. */
@Component
public final class TransactionalDomainWrites implements DomainWrites {
    private final TransactionTemplate transaction;
    private final JdbcTemplate jdbc;

    public TransactionalDomainWrites(PlatformTransactionManager manager, JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        transaction = new TransactionTemplate(manager);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transaction.setTimeout(10);
    }

    @Override
    public <T> T execute(Supplier<T> mutation) {
        for (int attempt = 0; ; attempt++) {
            try {
                return executeOnce(mutation);
            } catch (PessimisticLockingFailureException conflict) {
                // The previous transaction has rolled back. The callback must re-read state.
                if (attempt >= 1) {
                    throw conflict;
                }
            }
        }
    }

    private <T> T executeOnce(Supplier<T> mutation) {
        return transaction.execute(status -> {
            Integer guard = jdbc.queryForObject(
                    "SELECT id FROM business_write_guard WHERE id=1 FOR UPDATE", Integer.class);
            if (guard == null || guard != 1) {
                throw new IllegalStateException("Business write guard unavailable");
            }
            return mutation.get();
        });
    }
}
