package com.backhaulconnect;

import com.backhaulconnect.shared.infrastructure.TransactionalDomainWrites;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TransactionRetryTest {
    @Test void DD03_retriesRolledBackLockFailureOnceAndDoesNotDuplicateMutation() {
        var jdbc = mock(JdbcTemplate.class);
        var manager = mock(PlatformTransactionManager.class);
        var status = mock(TransactionStatus.class);
        when(manager.getTransaction(any(TransactionDefinition.class))).thenReturn(status);
        when(jdbc.queryForObject(any(String.class), eq(Integer.class)))
                .thenThrow(new CannotAcquireLockException("Synthetic lock conflict"))
                .thenReturn(1);
        var calls = new AtomicInteger();
        var writes = new TransactionalDomainWrites(manager, jdbc);
        assertEquals(1, writes.execute(calls::incrementAndGet));
        assertEquals(1, calls.get());
        verify(manager).rollback(status);
        verify(manager).commit(status);
    }

    @Test void DD03_doesNotRetryArbitraryApplicationFailure() {
        var jdbc = mock(JdbcTemplate.class);
        var manager = mock(PlatformTransactionManager.class);
        var status = mock(TransactionStatus.class);
        when(manager.getTransaction(any(TransactionDefinition.class))).thenReturn(status);
        when(jdbc.queryForObject(any(String.class), eq(Integer.class))).thenReturn(1);
        var calls = new AtomicInteger();
        var writes = new TransactionalDomainWrites(manager, jdbc);
        assertThrows(IllegalArgumentException.class, () -> writes.execute(() -> {
            calls.incrementAndGet(); throw new IllegalArgumentException("Synthetic application failure");
        }));
        assertEquals(1, calls.get());
        verify(manager).rollback(status);
        verify(manager, never()).commit(any());
    }
}
