package com.backhaulconnect.admin.infrastructure;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.admin.domain.AdminRepository;
import com.backhaulconnect.booking.domain.BookingStatus;
import com.backhaulconnect.booking.infrastructure.BookingInputJson;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.trip.domain.TripStatus;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.*;

@Repository
@Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
public class JdbcAdminRepository implements AdminRepository {
    private final JdbcTemplate jdbc;private final BookingInputJson inputs;
    public JdbcAdminRepository(JdbcTemplate jdbc,BookingInputJson inputs) {this.jdbc=jdbc;this.inputs=inputs;}
    private Instant instant(ResultSet rs,String column) throws SQLException {
        var value=rs.getObject(column,LocalDateTime.class);return value==null?null:value.toInstant(ZoneOffset.UTC);
    }
    private Location location(ResultSet rs,String prefix) throws SQLException {
        return new Location(rs.getString(prefix+"_label"),rs.getBigDecimal(prefix+"_lat"),rs.getBigDecimal(prefix+"_lon"));
    }
    private Capacity capacity(ResultSet rs,String weight,String volume) throws SQLException {return new Capacity(rs.getBigDecimal(weight),rs.getBigDecimal(volume));}
    private <T> PageSlice<T> page(String table,String select,String predicate,List<Object> parameters,int page,int size,RowMapper<T> mapper) {
        long total=jdbc.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE "+predicate,Long.class,parameters.toArray());
        var args=new ArrayList<>(parameters);args.add(size);args.add((long)page*size);
        var items=jdbc.query("SELECT "+select+" FROM "+table+" WHERE "+predicate+" ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?",mapper,args.toArray());
        return new PageSlice<>(items,page,size,total);
    }
    @Override public PageSlice<UserSummary> users(int page,int size,AccountStatus status) {
        return page("users","id,name,email,phone,role,status,row_version",status==null?"1=1":"status=?",status==null?List.of():List.of(status.name()),page,size,
                (rs,i)->new UserSummary(rs.getLong("id"),rs.getString("name"),rs.getString("email"),rs.getString("phone"),Role.valueOf(rs.getString("role")),AccountStatus.valueOf(rs.getString("status")),rs.getLong("row_version")));
    }
    private String tripStatus() {return "CASE WHEN status='OPEN' AND departure_at<=? THEN 'EXPIRED' ELSE status END";}
    @Override public PageSlice<TripSummary> trips(int page,int size,TripStatus status,Instant now) {
        String predicate=status==null?"1=1":tripStatus()+"=?";
        return page("backhaul_trips","id,vehicle_id,origin_label,origin_lat,origin_lon,destination_label,destination_lat,destination_lon,departure_at,latest_arrival_at,remaining_weight_kg,remaining_volume_m3,status,row_version",
                predicate,status==null?List.of():List.of(LocalDateTime.ofInstant(now,ZoneOffset.UTC),status.name()),page,size,(rs,i)->{
                    var stored=TripStatus.valueOf(rs.getString("status"));var departure=instant(rs,"departure_at");
                    return new TripSummary(rs.getLong("id"),rs.getLong("vehicle_id"),location(rs,"origin"),location(rs,"destination"),departure,instant(rs,"latest_arrival_at"),
                            capacity(rs,"remaining_weight_kg","remaining_volume_m3"),stored==TripStatus.OPEN && !now.isBefore(departure)?TripStatus.EXPIRED:stored,rs.getLong("row_version"));
                });
    }
    @Override public PageSlice<RequestSummary> requests(int page,int size,RequestStatus status,Instant now) {
        String effective="CASE WHEN status IN ('OPEN','PENDING_BOOKING') AND latest_pickup_at<? THEN 'EXPIRED' ELSE status END";
        return page("shipment_requests","id,cargo_name,cargo_category,cargo_weight_kg,cargo_volume_m3,pickup_label,pickup_lat,pickup_lon,dropoff_label,dropoff_lat,dropoff_lon,earliest_pickup_at,latest_pickup_at,delivery_deadline_at,budget_thb,max_detour_km,status,row_version",
                status==null?"1=1":effective+"=?",status==null?List.of():List.of(LocalDateTime.ofInstant(now,ZoneOffset.UTC),status.name()),page,size,(rs,i)->{
                    var plan=new ShipmentPlan(new Cargo(rs.getString("cargo_name"),CargoCategory.valueOf(rs.getString("cargo_category")),capacity(rs,"cargo_weight_kg","cargo_volume_m3")),
                            location(rs,"pickup"),location(rs,"dropoff"),new PickupWindow(instant(rs,"earliest_pickup_at"),instant(rs,"latest_pickup_at"),instant(rs,"delivery_deadline_at")),rs.getBigDecimal("budget_thb"),rs.getBigDecimal("max_detour_km"));
                    var stored=RequestStatus.valueOf(rs.getString("status"));
                    return new RequestSummary(rs.getLong("id"),plan,(stored==RequestStatus.OPEN || stored==RequestStatus.PENDING_BOOKING) && plan.window().expired(now)?RequestStatus.EXPIRED:stored,rs.getLong("row_version"));
                });
    }
    @Override public PageSlice<BookingSummary> bookings(int page,int size,BookingStatus status) {
        return page("bookings","id,trip_id,request_id,status,booking_input_snapshot_json,quoted_amount_thb,created_at,accepted_at,delivered_at,row_version",
                status==null?"1=1":"status=?",status==null?List.of():List.of(status.name()),page,size,
                (rs,i)->new BookingSummary(rs.getLong("id"),rs.getLong("trip_id"),rs.getLong("request_id"),BookingStatus.valueOf(rs.getString("status")),inputs.decode(rs.getString("booking_input_snapshot_json")),
                        rs.getBigDecimal("quoted_amount_thb"),instant(rs,"created_at"),instant(rs,"accepted_at"),instant(rs,"delivered_at"),rs.getLong("row_version")));
    }
    @Override public OutstandingWork outstanding(long userId) {
        long trips=jdbc.queryForObject("SELECT COUNT(*) FROM backhaul_trips t JOIN vehicles v ON v.id=t.vehicle_id WHERE v.owner_id=? AND t.status='OPEN'",Long.class,userId);
        long requests=jdbc.queryForObject("SELECT COUNT(*) FROM shipment_requests WHERE shipper_id=? AND status='OPEN'",Long.class,userId);
        long bookings=jdbc.queryForObject("""
                SELECT COUNT(*) FROM bookings b JOIN backhaul_trips t ON t.id=b.trip_id
                JOIN vehicles v ON v.id=t.vehicle_id JOIN shipment_requests r ON r.id=b.request_id
                WHERE (v.owner_id=? OR r.shipper_id=?) AND b.status IN ('PENDING','ACCEPTED','PICKED_UP','IN_TRANSIT')
                """,Long.class,userId,userId);
        return new OutstandingWork(trips,requests,bookings);
    }

    @Override public long activeAdministratorCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role='ADMINISTRATOR' AND status='ACTIVE'",Long.class);
    }
}
