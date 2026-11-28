package com.backhaulconnect.impact.infrastructure;

import com.backhaulconnect.booking.infrastructure.BookingInputJson;
import com.backhaulconnect.booking.infrastructure.RouteEvidenceJson;
import com.backhaulconnect.impact.domain.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.*;

@Repository
public class JdbcImpactRepository implements ImpactRepository {
    private final JdbcTemplate jdbc;
    private final BookingInputJson inputs;
    private final RouteEvidenceJson routes;
    public JdbcImpactRepository(JdbcTemplate jdbc, BookingInputJson inputs, RouteEvidenceJson routes) {
        this.jdbc = jdbc;this.inputs = inputs;this.routes = routes;
    }
    private LocalDateTime utc(Instant value) { return LocalDateTime.ofInstant(value,ZoneOffset.UTC); }
    @Override @Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
    public Snapshot snapshot(Scope scope, long actorId, Instant from, Instant to, Instant asOf) {
        String owner = switch(scope) {case SYSTEM -> "";case CARRIER -> " AND v.owner_id=?";case SHIPPER -> " AND r.shipper_id=?";};
        var args = new ArrayList<Object>(List.of(utc(from),utc(to)));
        if(scope != Scope.SYSTEM)args.add(actorId);
        var completed = jdbc.query("""
                SELECT b.trip_id,r.shipper_id,b.booking_input_snapshot_json,b.accepted_route_metrics_json,b.quoted_amount_thb,
                       i.id AS baseline_id,i.reference_cost_thb,i.avoided_separate_distance_km,i.original_factor,
                       i.separate_factor,i.loaded_factor,i.cost_source,i.emission_source,i.assumptions,i.source_kind
                FROM bookings b JOIN backhaul_trips t ON t.id=b.trip_id JOIN vehicles v ON v.id=t.vehicle_id JOIN shipment_requests r ON r.id=b.request_id
                LEFT JOIN impact_baselines i ON i.booking_id=b.id
                WHERE b.status='DELIVERED' AND b.delivered_at>=? AND b.delivered_at<?
                """ + owner + " ORDER BY b.id", (rs,index) -> {
                    ImpactBaseline baseline = rs.getObject("baseline_id") == null ? null : new ImpactBaseline(
                            rs.getBigDecimal("reference_cost_thb"),rs.getBigDecimal("avoided_separate_distance_km"),
                            rs.getBigDecimal("original_factor"),rs.getBigDecimal("separate_factor"),rs.getBigDecimal("loaded_factor"),
                            rs.getString("cost_source"),rs.getString("emission_source"),rs.getString("assumptions"),rs.getString("source_kind"));
                    return new ImpactSample(rs.getLong("trip_id"),rs.getLong("shipper_id"),inputs.decode(rs.getString("booking_input_snapshot_json")),
                            routes.decode(rs.getString("accepted_route_metrics_json")).metrics(),rs.getBigDecimal("quoted_amount_thb"),baseline);
                },args.toArray());
        if(scope == Scope.CARRIER)return new Snapshot(completed,null,null,Map.of());
        String requestOwner = scope == Scope.SHIPPER ? " AND r.shipper_id=?" : "";
        var cohortArgs = new ArrayList<Object>(List.of(utc(from),utc(to),utc(asOf)));
        if(scope == Scope.SHIPPER)cohortArgs.add(actorId);
        String cohort = "r.latest_pickup_at>=? AND r.latest_pickup_at<? AND r.latest_pickup_at<=?"+requestOwner;
        long size = jdbc.queryForObject("SELECT COUNT(*) FROM shipment_requests r WHERE "+cohort,Long.class,cohortArgs.toArray());
        var successes = jdbc.query("""
                SELECT DISTINCT r.id,JSON_UNQUOTE(JSON_EXTRACT(b.accepted_route_metrics_json,'$.source.kind')) AS source_kind
                FROM shipment_requests r JOIN bookings b ON b.request_id=r.id
                WHERE b.status IN ('ACCEPTED','PICKED_UP','IN_TRANSIT','DELIVERED') AND
                """+cohort,(rs,index) -> Map.entry(rs.getLong("id"),rs.getString("source_kind")),cohortArgs.toArray());
        var counts = new TreeMap<String,Long>();successes.forEach(e -> counts.merge(e.getValue(),1L,Long::sum));
        return new Snapshot(completed,size,successes.stream().map(Map.Entry::getKey).distinct().count(),counts);
    }
}
