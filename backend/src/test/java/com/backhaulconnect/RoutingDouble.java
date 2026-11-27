package com.backhaulconnect;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.shared.domain.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
/** Test scope only; explicit FIXTURE provenance, never an application fallback. */
final class RoutingDouble implements RoutingService {
    private final Clock clock;
    final AtomicReference<Runnable> beforeReturn=new AtomicReference<>(()->{});
    volatile boolean unavailable,withGeometry;
    volatile RoutingService delegate;
    volatile BigDecimal original=new BigDecimal("600"),rerouted=new BigDecimal("605");
    RoutingDouble(Clock clock){this.clock=clock;}
    void reset(){delegate=null;unavailable=false;withGeometry=false;original=new BigDecimal("600");rerouted=new BigDecimal("605");beforeReturn.set(()->{});}
    public RouteMetrics compare(Location a,Location b,Location c,Location d){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw new AssertionError("Routing called inside a transaction/write guard");
        beforeReturn.get().run();if(delegate!=null)return delegate.compare(a,b,c,d);if(unavailable)throw new DomainFailure("ROUTING_UNAVAILABLE","Explicit routing test failure");
        return new RouteMetrics(new RouteSource(RouteSource.Kind.FIXTURE,"test-double","synthetic-driving",null,"phase4-routing-double"),Checks.now(clock),original,rerouted,new BigDecimal("3600"),List.of(new BigDecimal("900"),new BigDecimal("1800"),new BigDecimal("900")),withGeometry?new Geometry(List.of(List.of(a.longitude(),a.latitude()),List.of(d.longitude(),d.latitude()))):null,withGeometry?new Geometry(List.of(List.of(a.longitude(),a.latitude()),List.of(b.longitude(),b.latitude()),List.of(c.longitude(),c.latitude()),List.of(d.longitude(),d.latitude()))):null);
    }
}
