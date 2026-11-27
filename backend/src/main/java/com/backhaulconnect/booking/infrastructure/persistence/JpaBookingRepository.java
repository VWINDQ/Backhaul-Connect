package com.backhaulconnect.booking.infrastructure.persistence;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.booking.infrastructure.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.trip.domain.PricePolicy;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
@Repository
public class JpaBookingRepository implements BookingRepository {
    private final BookingJpaRepository repository;private final JdbcTemplate jdbc;private final RouteEvidenceJson routes;private final BookingInputJson inputs;
    public JpaBookingRepository(BookingJpaRepository repository,JdbcTemplate jdbc,RouteEvidenceJson routes,BookingInputJson inputs){this.repository=repository;this.jdbc=jdbc;this.routes=routes;this.inputs=inputs;}
    public Optional<Booking> findById(long id){return repository.findById(id).map(this::domain);}
    public boolean visibleTo(long id,long actor){return repository.visible(id,actor)>0;}
    public boolean requestBusy(long id){return repository.existsByRequestIdAndStatusIn(id,List.of("PENDING","ACCEPTED","PICKED_UP","IN_TRANSIT"));}
    public boolean tripConfirmed(long id){return repository.existsByTripIdAndStatusIn(id,List.of("ACCEPTED","PICKED_UP","IN_TRANSIT"));}
    public List<Booking> pendingForTrip(long id){return repository.findByTripIdAndStatusOrderByIdAsc(id,"PENDING").stream().map(this::domain).toList();}
    public List<Booking> pendingForRequest(long id){return repository.findByRequestIdAndStatusOrderByIdAsc(id,"PENDING").stream().map(this::domain).toList();}
    public PageSlice<Booking> findOwned(long actor,int page,int size,BookingStatus status){var result=repository.owned(actor,status==null?null:status.name(),PageRequest.of(page,size));return new PageSlice<>(result.getContent().stream().map(this::domain).toList(),page,size,result.getTotalElements());}
    public List<BookingStatusEvent> history(long id){return jdbc.query("SELECT * FROM booking_status_events WHERE booking_id=? ORDER BY id",(rs,index)->new BookingStatusEvent(rs.getLong("id"),rs.getString("previous_status")==null?null:BookingStatus.valueOf(rs.getString("previous_status")),BookingStatus.valueOf(rs.getString("next_status")),new ActorRef(ActorRef.Kind.valueOf(rs.getString("actor_kind")),rs.getObject("actor_user_id",Long.class)),rs.getObject("occurred_at",LocalDateTime.class).toInstant(ZoneOffset.UTC),rs.getString("reason_code")==null?null:BookingReason.valueOf(rs.getString("reason_code"))),id);}
    public Booking save(Booking b){
        var e=b.id()==null?new BookingJpaEntity():repository.findById(b.id()).orElseThrow(()->new DomainFailure("NOT_FOUND","Resource not found"));if(e.id!=null)Checks.version(b.rowVersion(),e.rowVersion);
        if(e.id!=null){var stored=domain(e);if(!stored.quote().equals(b.quote()) || !stored.input().equals(b.input()) || stored.tripId()!=b.tripId() || stored.requestId()!=b.requestId())throw new IllegalStateException("Immutable booking snapshot changed");}
        var q=b.quote();var m=q.evidence().metrics();var quantity=b.input().request().cargo().capacity();e.tripId=b.tripId();e.requestId=b.requestId();e.status=b.status().name();e.quotedAmountThb=q.amountThb();e.quotedAt=q.quotedAt();e.basePrice=q.price().basePriceThb();e.rate=q.price().detourRateThbPerKm();e.tripRevision=q.tripRevision();e.requestRevision=q.requestRevision();e.vehicleRevision=q.vehicleRevision();e.weight=quantity.weightKg();e.volume=quantity.volumeM3();e.originalDistance=m.originalDistanceKm();e.newDistance=m.newDistanceKm();e.detour=m.detourKm();e.evidence=routes.encode(q.evidence());e.acceptedEvidence=b.acceptedEvidence()==null?null:routes.encode(b.acceptedEvidence());e.input=inputs.encode(b.input());e.createdAt=b.createdAt();e.updatedAt=b.updatedAt();e.acceptedAt=b.acceptedAt();e.deliveredAt=b.deliveredAt();
        e=repository.saveAndFlush(e);for(var event:b.newEvents())jdbc.update("INSERT INTO booking_status_events(booking_id,previous_status,next_status,actor_user_id,actor_kind,occurred_at,reason_code) VALUES(?,?,?,?,?,?,?)",e.id,event.previousStatus()==null?null:event.previousStatus().name(),event.nextStatus().name(),event.actor().userId(),event.actor().kind().name(),LocalDateTime.ofInstant(event.occurredAt(),ZoneOffset.UTC),event.reasonCode()==null?null:event.reasonCode().name());return domain(e);
    }
    private Booking domain(BookingJpaEntity e){
        var evidence=routes.decode(e.evidence);var input=inputs.decode(e.input);var q=new FreightQuote(e.quotedAmountThb,e.quotedAt,e.tripRevision,e.requestRevision,e.vehicleRevision,new PricePolicy(e.basePrice,e.rate),evidence);var m=evidence.metrics();var cargo=input.request().cargo().capacity();
        if(m.originalDistanceKm().compareTo(e.originalDistance)!=0 || m.newDistanceKm().compareTo(e.newDistance)!=0 || m.detourKm().compareTo(e.detour)!=0 || cargo.weightKg().compareTo(e.weight)!=0 || cargo.volumeM3().compareTo(e.volume)!=0 || !input.trip().price().equals(q.price()))throw new IllegalStateException("Booking snapshots disagree");
        return new Booking(e.id,e.tripId,e.requestId,e.rowVersion,q,input,BookingStatus.valueOf(e.status),e.createdAt,e.updatedAt,e.acceptedAt,e.deliveredAt,e.acceptedEvidence==null?null:routes.decode(e.acceptedEvidence));
    }
}
