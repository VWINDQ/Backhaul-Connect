package com.backhaulconnect.booking.application;
import com.backhaulconnect.account.domain.User;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.shared.domain.Checks;
import com.backhaulconnect.shipment.domain.ShipmentRequest;
import com.backhaulconnect.trip.domain.BackhaulTrip;
import com.backhaulconnect.vehicle.domain.Vehicle;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.UUID;

@Service
public final class BookingValidation {
    public record Validated(RouteEvidence evidence,java.math.BigDecimal amountThb) {}
    private final RoutingService routing;private final QuoteSigner signer;private final Clock clock;private final EligibilityPolicy policy=new EligibilityPolicy();
    public BookingValidation(RoutingService routing,QuoteSigner signer,Clock clock){this.routing=routing;this.signer=signer;this.clock=clock;}
    public void basic(BackhaulTrip trip,ShipmentRequest request,Vehicle vehicle,User carrier,User shipper,boolean pending){policy.basic(trip,request,vehicle,carrier,shipper,Checks.now(clock),pending);}
    /** Call only before DomainWrites.execute; no public quote issuance endpoint in Phase 4. */
    public Validated route(BackhaulTrip trip,ShipmentRequest request){
        return evaluate(trip,request,acquire(trip,request));
    }
    public RouteMetrics acquire(BackhaulTrip trip,ShipmentRequest request){
        if(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())throw new IllegalStateException("Routing cannot run inside a transaction/write guard");
        var route=trip.plan().route();var plan=request.plan();return routing.compare(route.origin(),plan.pickup(),plan.dropoff(),route.destination());
    }
    public Validated evaluate(BackhaulTrip trip,ShipmentRequest request,RouteMetrics metrics){return new Validated(policy.evaluate(trip,request,metrics,Checks.now(clock)),policy.amount(trip,metrics));}
    public String issue(long actorId,BackhaulTrip trip,ShipmentRequest request,Vehicle vehicle,Validated validated){
        var now=Checks.now(clock);return signer.sign(new QuoteClaims(actorId,request.id(),trip.id(),trip.contentRevision(),request.contentRevision(),vehicle.contentRevision(),validated.amountThb(),validated.evidence().metrics().detourKm(),now,now.plusSeconds(600),UUID.randomUUID().toString()));
    }
    public QuoteClaims verify(String token,long actor,long request,long trip){var claims=signer.verify(token);claims.requireFor(actor,request,trip,Checks.now(clock));return claims;}
}
