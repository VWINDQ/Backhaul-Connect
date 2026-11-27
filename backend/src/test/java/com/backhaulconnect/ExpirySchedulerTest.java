package com.backhaulconnect;
import com.backhaulconnect.booking.application.ExpiryWorker;
import com.backhaulconnect.booking.infrastructure.ExpiryScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import java.util.Map;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ExpirySchedulerTest {
    @Test void actualSpringScheduledTriggerRetriesAfterFailedTick() throws Exception {
        var worker=mock(ExpiryWorker.class);var ticks=new CountDownLatch(2);var calls=new java.util.concurrent.atomic.AtomicInteger();
        when(worker.runBatch()).thenAnswer(invocation->{ticks.countDown();if(calls.incrementAndGet()==1)throw new IllegalStateException("Test-only transient worker failure");return 0;});
        try(var context=new AnnotationConfigApplicationContext()){
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test",Map.of("backhaul.expiry.enabled","true","backhaul.expiry.delay-ms","10","backhaul.expiry.initial-delay-ms","0")));
            context.registerBean(ExpiryWorker.class,()->worker);context.register(ExpiryScheduler.class);context.refresh();assertTrue(ticks.await(5,TimeUnit.SECONDS));
        }
        assertTrue(calls.get()>=2);
    }
    @Test void schedulerCanBeDisabledForDeterministicIntegrationClock() {
        try(var context=new AnnotationConfigApplicationContext()){
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test",Map.of("backhaul.expiry.enabled","false")));
            context.register(ExpiryScheduler.class);context.refresh();assertTrue(context.getBeansOfType(ExpiryScheduler.class).isEmpty());
        }
    }
}
