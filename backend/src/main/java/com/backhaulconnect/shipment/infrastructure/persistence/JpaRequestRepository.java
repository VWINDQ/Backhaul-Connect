package com.backhaulconnect.shipment.infrastructure.persistence;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.shared.domain.*;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.PageRequest;
import java.time.*;
import java.util.*;
@Repository
public class JpaRequestRepository implements RequestRepository {
    private final RequestJpaRepository repository;private final Clock clock;
    public JpaRequestRepository(RequestJpaRepository repository,Clock clock){this.repository=repository;this.clock=clock;}
    public Optional<ShipmentRequest> findById(long id){return repository.findById(id).map(this::domain);}
    public PageSlice<ShipmentRequest> findOwned(long owner,int page,int size,RequestStatus status,Instant now){var result=repository.owned(owner,status==null?null:status.name(),now,PageRequest.of(page,size));return new PageSlice<>(result.getContent().stream().map(this::domain).toList(),page,size,result.getTotalElements());}
    public boolean hasOutstandingBooking(long id){return repository.outstanding(id)>0;}
    public List<ShipmentRequest> findDue(Instant now,int limit){return repository.due(now,limit).stream().map(this::domain).toList();}
    public ShipmentRequest save(ShipmentRequest request){
        var e=request.id()==null?new RequestJpaEntity():repository.findById(request.id()).orElseThrow(()->new DomainFailure("NOT_FOUND","Resource not found"));
        if(e.id!=null)Checks.version(request.rowVersion(),e.rowVersion);var now=Checks.now(clock);if(e.id==null)e.createdAt=now;var p=request.plan();
        e.shipperId=request.shipperId();e.cargoName=p.cargo().name();e.cargoCategory=p.cargo().category().name();e.cargoWeightKg=p.cargo().capacity().weightKg();e.cargoVolumeM3=p.cargo().capacity().volumeM3();
        e.pickupLabel=p.pickup().label();e.pickupLat=p.pickup().latitude();e.pickupLon=p.pickup().longitude();e.dropoffLabel=p.dropoff().label();e.dropoffLat=p.dropoff().latitude();e.dropoffLon=p.dropoff().longitude();
        e.earliestPickupAt=p.window().earliestPickupAt();e.latestPickupAt=p.window().latestPickupAt();e.deliveryDeadlineAt=p.window().deliveryDeadlineAt();e.budgetThb=p.budgetThb();e.maxDetourKm=p.maxDetourKm();e.status=request.status().name();e.contentRevision=request.contentRevision();e.updatedAt=now;return domain(repository.saveAndFlush(e));
    }
    private ShipmentRequest domain(RequestJpaEntity e){
        var plan=new ShipmentPlan(new Cargo(e.cargoName,CargoCategory.valueOf(e.cargoCategory),new Capacity(e.cargoWeightKg,e.cargoVolumeM3)),new Location(e.pickupLabel,e.pickupLat,e.pickupLon),new Location(e.dropoffLabel,e.dropoffLat,e.dropoffLon),new PickupWindow(e.earliestPickupAt,e.latestPickupAt,e.deliveryDeadlineAt),e.budgetThb,e.maxDetourKm);
        return new ShipmentRequest(e.id,e.shipperId,plan,RequestStatus.valueOf(e.status),e.rowVersion,e.contentRevision);
    }
}
