package com.backhaulconnect.demo.infrastructure;

import com.backhaulconnect.demo.application.DemoSeedConfig;

import com.backhaulconnect.account.application.*;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.booking.application.*;
import com.backhaulconnect.booking.domain.Booking;
import com.backhaulconnect.matching.application.MatchingService;
import com.backhaulconnect.shared.application.DomainWrites;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shipment.application.RequestService;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.trip.application.TripService;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.vehicle.application.VehicleService;
import com.backhaulconnect.vehicle.domain.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/** Explicit CLI helper only: no component/runner annotation and no public seed endpoint. */
public final class SyntheticDemoSeeder {
    private final ConfigurableApplicationContext context;
    private final JdbcTemplate jdbc;
    private final DomainWrites writes;
    private final Instant now;
    private final Instant departure;
    public SyntheticDemoSeeder(ConfigurableApplicationContext context) {
        this.context = context;
        jdbc = context.getBean(JdbcTemplate.class);
        writes = context.getBean(DomainWrites.class);
        now = Checks.now(context.getBean(Clock.class));
        departure = now.atOffset(ZoneOffset.UTC).toLocalDate().plusDays(7).atTime(1,0).toInstant(ZoneOffset.UTC);
    }
    private static BigDecimal n(String value) { return new BigDecimal(value); }
    private static Capacity capacity(String weight, String volume) { return new Capacity(n(weight),n(volume)); }
    private Location point(String name, String latitude, String longitude) {
        return new Location("SYNTHETIC DEMO " + name,n(latitude),n(longitude));
    }
    private <T> T as(User user, Supplier<T> action) {
        var previous = SecurityContextHolder.getContext();
        var security = SecurityContextHolder.createEmptyContext();
        security.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user.email(),null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name()))));
        SecurityContextHolder.setContext(security);
        try { return action.get(); } finally { SecurityContextHolder.setContext(previous); }
    }
    private User register(DemoSeedConfig.Credentials credentials, String role) {
        return context.getBean(AccountService.class).register("SYNTHETIC DEMO " + role,credentials.email(),
                credentials.phone(),credentials.password(),role);
    }
    private BackhaulTrip trip(User carrier, String name, String latitude, String weight, String volume, String price, boolean knownLoad) {
        return as(carrier, () -> {
            var vehicle = context.getBean(VehicleService.class).create("DEMO-" + name,VehicleType.TRUCK,
                    capacity("1000","5"),Set.of(CargoCategory.GENERAL,CargoCategory.AGRICULTURAL));
            var draft = new TripService.Draft(new Route(point("origin " + name,latitude,"99"),point("destination","13.7","100.5")),
                    new TimeRange(departure,departure.plusSeconds(14*3600)),capacity(weight,volume),n("50"),
                    new PricePolicy(n(price),n("20")),new OriginalLoad(knownLoad?n("400"):null,knownLoad?n("1"):null));
            return context.getBean(TripService.class).create(vehicle.id(),draft);
        });
    }
    private ShipmentRequest request(User shipper, String name) {
        return as(shipper, () -> context.getBean(RequestService.class).create(new ShipmentPlan(
                new Cargo("SYNTHETIC DEMO " + name,CargoCategory.GENERAL,capacity("300","1.2")),
                point("pickup","18.5","99.1"),point("dropoff","13.8","100.6"),
                new PickupWindow(departure,departure.plusSeconds(3*3600),departure.plusSeconds(13*3600)),n("2500"),n("50"))));
    }
    private Booking booking(User carrier, User shipper, BackhaulTrip trip, String example, boolean accept, boolean deliver) {
        var request = request(shipper,example);
        var booking = as(shipper, () -> {
            var quote = context.getBean(MatchingService.class).compare(request.id(),trip.id(),null);
            return context.getBean(BookingService.class).submit(request.id(),trip.id(),quote.quoteToken());
        });
        if (!accept) return booking;
        booking = as(carrier, () -> context.getBean(BookingService.class).accept(bookingId(request.id()),null));
        if (!deliver) return booking;
        final long id = booking.id();
        return as(carrier, () -> {
            var tracking = context.getBean(TrackingService.class);
            tracking.update(id,null,TrackingService.Action.PICKUP);
            tracking.update(id,null,TrackingService.Action.START_DELIVERY);
            return tracking.update(id,null,TrackingService.Action.DELIVER);
        });
    }
    private long bookingId(long requestId) {
        return jdbc.queryForObject("SELECT id FROM bookings WHERE request_id=?",Long.class,requestId);
    }
    public Map<String,Object> seed(DemoSeedConfig config) {
        if (!"FIXTURE".equals(context.getEnvironment().getProperty("backhaul.routing.mode")))
            throw new IllegalStateException("Seed requires explicit FIXTURE mode");
        var adminCredentials = config.administrator();
        var hash = context.getBean(PasswordHasher.class).hash(adminCredentials.password()); // Never under write guard.
        User admin = writes.execute(() -> {
            for (String table : List.of("users","vehicles","backhaul_trips","shipment_requests","bookings","impact_baselines"))
                if (jdbc.queryForObject("SELECT COUNT(*) FROM " + table,Long.class) != 0)
                    throw new IllegalStateException("Demo database already contains data; never overwrite or reset");
            return context.getBean(AccountRepository.class).save(User.restore(null,"SYNTHETIC DEMO ADMINISTRATOR",
                    adminCredentials.email(),adminCredentials.phone(),hash,AccountStatus.ACTIVE,0,Role.ADMINISTRATOR));
        }); // Atomic empty-database claim: concurrent second seed cannot pass this guard.
        User carrier = register(config.carrier(),"CARRIER");
        User shipper = register(config.shipper(),"SHIPPER");
        var a = trip(carrier,"A","18.7","600","2.4","1700",false);
        var b = trip(carrier,"B","18.8","375","1.5","800",false);
        var c = trip(carrier,"C","18.9","200","1.8","790",false);
        var d = trip(carrier,"D","19","900","4","700",false);
        var open = request(shipper,"OPEN MATCHING");
        var ranked = as(shipper, () -> context.getBean(MatchingService.class).search(open.id(),null));
        if (!ranked.items().stream().map(item -> item.match().tripId()).toList().equals(List.of(b.id(),a.id(),d.id())))
            throw new IllegalStateException("Synthetic matching fixture ranking changed");
        var pending = booking(carrier,shipper,trip(carrier,"PENDING","18.7","600","2.4","1700",false),"PENDING",false,false);
        var accepted = booking(carrier,shipper,trip(carrier,"ACCEPTED","18.7","600","2.4","1700",true),"ACCEPTED",true,false);
        var delivered = booking(carrier,shipper,trip(carrier,"DELIVERED","18.7","600","2.4","1700",true),"DELIVERED SIMULATION",true,true);
        writes.execute(() -> jdbc.update("""
                INSERT INTO impact_baselines(booking_id,reference_cost_thb,avoided_separate_distance_km,original_factor,
                    separate_factor,loaded_factor,cost_source,emission_source,assumptions,source_kind,created_at)
                VALUES(?,3500,10,0.5,0.1,1,'Synthetic correctness cost, not observed','Synthetic correctness factors, not observed',
                    'SYNTHETIC DEMO simulation only; kg CO2/km factors are arbitrary test inputs, not scientific evidence or measured benefit',
                    'SYNTHETIC',?)
                """,delivered.id(),LocalDateTime.ofInstant(now,ZoneOffset.UTC)));
        var manifest = new LinkedHashMap<String,Object>();
        manifest.put("schemaVersion","1");manifest.put("sourceKind","SYNTHETIC");manifest.put("routingMode","FIXTURE");
        manifest.put("datasetVersion","phase5-demo-v1");manifest.put("seededAt",now.toString());
        manifest.put("departureAt",departure.toString());manifest.put("fixtureTripIds",Map.of("A",a.id().toString(),"B",b.id().toString(),"C",c.id().toString(),"D",d.id().toString()));
        manifest.put("openRequestId",open.id().toString());manifest.put("bookingIds",Map.of("PENDING",pending.id().toString(),"ACCEPTED",accepted.id().toString(),"DELIVERED",delivered.id().toString()));
        manifest.put("accountIds",Map.of("CARRIER",carrier.id().toString(),"SHIPPER",shipper.id().toString(),"ADMINISTRATOR",admin.id().toString()));
        manifest.put("initialBalancedOrder",List.of("B","A","D"));manifest.put("initialBalancedScores",ranked.items().stream().map(item -> item.match().displayScore().toPlainString()).toList());
        var impact = as(shipper, () -> context.getBean(com.backhaulconnect.impact.application.ImpactService.class)
                .summary(now.minusSeconds(1),Checks.now(context.getBean(Clock.class)),false));
        manifest.put("impactExample",context.getBean(com.backhaulconnect.impact.web.ImpactProjection.class).view(impact));
        manifest.put("limitations",List.of("All data synthetic; no real delivery, road-route or impact claim",
                "Completed example is a lifecycle simulation now with a future planned schedule",
                "Future request cohort has not matured: current matching success rate is N/A, not fabricated",
                "Pending example remains OPEN trip capacity and can also appear in subsequent matching results",
                "No geometry exists in finite FIXTURE dataset; authorized geometry may remain unavailable",
                "Rerun refuses nonempty schema; partial failures are not automatically reset or retried"));
        return Collections.unmodifiableMap(manifest);
    }
}
