package com.backhaulconnect.shared.infrastructure;
import com.backhaulconnect.shared.application.StatusAudit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.Instant;
@Component
public final class CommittedStatusAudit implements StatusAudit {
    private static final Logger LOG=LoggerFactory.getLogger(CommittedStatusAudit.class);
    public void changed(String entity,long id,String previous,String next,Long actorId,String reason,Instant occurredAt) {
        if(!TransactionSynchronizationManager.isSynchronizationActive()) throw new IllegalStateException("Status audit requires a domain transaction");
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            public void afterCommit() {LOG.info("stateChange entity={} id={} previous={} next={} actor={} reason={} occurredAt={}",entity,id,previous,next,actorId,reason,occurredAt);}
        });
    }
}
