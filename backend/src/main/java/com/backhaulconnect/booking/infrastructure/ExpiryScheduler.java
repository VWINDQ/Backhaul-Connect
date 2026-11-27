package com.backhaulconnect.booking.infrastructure;
import com.backhaulconnect.booking.application.ExpiryWorker;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.*;
import org.slf4j.LoggerFactory;
@Configuration @EnableScheduling @ConditionalOnProperty(name="backhaul.expiry.enabled",havingValue="true",matchIfMissing=true)
public class ExpiryScheduler {
    private final ExpiryWorker worker;
    public ExpiryScheduler(ExpiryWorker worker){this.worker=worker;}
    @Scheduled(fixedDelayString="${backhaul.expiry.delay-ms:30000}",initialDelayString="${backhaul.expiry.initial-delay-ms:30000}")
    public void tick(){try{int changed=worker.runBatch();if(changed>0)LoggerFactory.getLogger(getClass()).info("Expiry batch changed {} resources",changed);}catch(RuntimeException failure){LoggerFactory.getLogger(getClass()).warn("Expiry batch failed; type={}; retry next tick",failure.getClass().getSimpleName());}}
}
