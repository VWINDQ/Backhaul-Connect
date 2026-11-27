package com.backhaulconnect.shared.application;
import java.time.Instant;
public interface StatusAudit {
    void changed(String entity,long id,String previous,String next,Long actorId,String reason,Instant occurredAt);
}
