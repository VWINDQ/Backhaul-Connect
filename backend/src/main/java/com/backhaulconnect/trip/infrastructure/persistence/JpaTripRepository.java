package com.backhaulconnect.trip.infrastructure.persistence;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.shared.domain.*;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.PageRequest;
import java.time.*;
import java.util.*;
@Repository
public class JpaTripRepository implements TripRepository {
    private final TripJpaRepository repository;private final Clock clock;
    public JpaTripRepository(TripJpaRepository repository,Clock clock){this.repository=repository;this.clock=clock;}
    public TripCandidateSet findAvailableCandidate(long id,Capacity cargo,CargoCategory category,Instant now){
        var rows=repository.availableOne(id,now,cargo.weightKg(),cargo.volumeM3(),category.name());
        return new TripCandidateSet(rows.size(),rows.stream().map(this::domain).toList());
    }
    public TripCandidateSet findAvailableCandidates(Capacity cargo,CargoCategory category,Instant now){
        long count=repository.availableCount(now);
        var rows=repository.available(now,cargo.weightKg(),cargo.volumeM3(),category.name());
        return new TripCandidateSet(count,rows.stream().map(this::domain).toList());
    }
    public Optional<BackhaulTrip> findById(long id){return repository.findById(id).map(this::domain);}
    public PageSlice<BackhaulTrip> findOwned(long owner,int page,int size,TripStatus status,Instant now){var result=repository.owned(owner,status==null?null:status.name(),now,PageRequest.of(page,size));return new PageSlice<>(result.getContent().stream().map(this::domain).toList(),page,size,result.getTotalElements());}
    public boolean hasOutstandingBooking(long id){return repository.outstanding(id)>0;}
    public boolean scheduleBlocked(long vehicle,TimeRange range,Long excluded,Instant now){return repository.blocked(vehicle,range.start(),range.end(),excluded,now)>0;}
    public List<BackhaulTrip> findForVehicle(long id){return repository.findByVehicleIdOrderByIdAsc(id).stream().map(this::domain).toList();}
    public List<BackhaulTrip> findDue(Instant now,int limit){return repository.due(now,limit).stream().map(this::domain).toList();}
    public BackhaulTrip save(BackhaulTrip trip){
        var e=trip.id()==null?new TripJpaEntity():repository.findById(trip.id()).orElseThrow(()->new DomainFailure("NOT_FOUND","Resource not found"));
        if(e.id!=null)Checks.version(trip.rowVersion(),e.rowVersion);var now=Checks.now(clock);if(e.id==null)e.createdAt=now;var p=trip.plan();
        e.vehicleId=trip.vehicleId();e.originLabel=p.route().origin().label();e.originLat=p.route().origin().latitude();e.originLon=p.route().origin().longitude();e.destinationLabel=p.route().destination().label();e.destinationLat=p.route().destination().latitude();e.destinationLon=p.route().destination().longitude();
        e.departureAt=p.schedule().start();e.latestArrivalAt=p.schedule().end();e.advertisedWeightKg=p.advertised().weightKg();e.advertisedVolumeM3=p.advertised().volumeM3();e.remainingWeightKg=trip.remaining().weightKg();e.remainingVolumeM3=trip.remaining().volumeM3();
        e.originalLoadWeightKg=p.originalLoad().weightKg();e.originalLoadVolumeM3=p.originalLoad().volumeM3();e.vehicleMaxWeightSnapshot=p.vehicleMaximum().weightKg();e.vehicleMaxVolumeSnapshot=p.vehicleMaximum().volumeM3();
        e.maxDetourKm=p.maxDetourKm();e.basePriceThb=p.price().basePriceThb();e.detourRateThbPerKm=p.price().detourRateThbPerKm();e.status=trip.status().name();e.contentRevision=trip.contentRevision();e.updatedAt=now;return domain(repository.saveAndFlush(e));
    }
    private BackhaulTrip domain(TripJpaEntity e){
        var route=new Route(new Location(e.originLabel,e.originLat,e.originLon),new Location(e.destinationLabel,e.destinationLat,e.destinationLon));
        var plan=new TripPlan(route,new TimeRange(e.departureAt,e.latestArrivalAt),new Capacity(e.advertisedWeightKg,e.advertisedVolumeM3),e.maxDetourKm,new PricePolicy(e.basePriceThb,e.detourRateThbPerKm),new OriginalLoad(e.originalLoadWeightKg,e.originalLoadVolumeM3),new Capacity(e.vehicleMaxWeightSnapshot,e.vehicleMaxVolumeSnapshot));
        return new BackhaulTrip(e.id,e.vehicleId,plan,new Capacity(e.remainingWeightKg,e.remainingVolumeM3),TripStatus.valueOf(e.status),e.rowVersion,e.contentRevision);
    }
}
