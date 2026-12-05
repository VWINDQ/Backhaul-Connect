package evaluation;

import com.backhaulconnect.BackhaulConnectApplication;
import com.backhaulconnect.account.application.*;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.shared.application.DomainWrites;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shipment.application.RequestService;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.trip.application.TripService;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.vehicle.application.VehicleService;
import com.backhaulconnect.vehicle.domain.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.ObjectMapper;

/** Explicit evaluation CLI only, never on application's component scan/classpath in production. */
public final class BenchmarkSeed {
    static <T>T as(User u,Supplier<T> action){
        var previous=SecurityContextHolder.getContext();var next=SecurityContextHolder.createEmptyContext();
        next.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(u.email(),null,List.of(new SimpleGrantedAuthority("ROLE_"+u.role()))));
        SecurityContextHolder.setContext(next);try{return action.get();}finally{SecurityContextHolder.setContext(previous);}
    }
    static BigDecimal n(String s){return new BigDecimal(s);}
    static Location point(String label,String lat,String lon){return new Location("SYNTHETIC_PHASE8 "+label,n(lat),n(lon));}
    public static void main(String[] args){
        try{seed();}catch(Exception failure){System.err.println("Phase8 seed refused/failed: "+failure.getClass().getSimpleName()+"; no reset/retry; credentials suppressed");System.exit(1);}
    }
    static void seed()throws Exception{
        var env=System.getenv();String url=env.get("P8_DB_URL"),password=env.get("P8_PASSWORD");
        if(!"SYNTHETIC_ONLY".equals(env.get("P8_MARKER"))||url==null||!url.matches("jdbc:mysql://127\\.0\\.0\\.1:13329/backhaul_bench_[a-f0-9]{12}")||password==null||password.length()<16)throw new IllegalArgumentException("Unsafe benchmark config");
        try(var c=DriverManager.getConnection(url,"phase8_app",env.get("P8_DB_PASSWORD"));var s=c.createStatement();var r=s.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()")){
            r.next();if(r.getLong(1)!=0)throw new IllegalStateException("Empty fresh schema required");
        }
        var properties=new HashMap<String,Object>();
        properties.put("spring.datasource.url",url+"?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true");properties.put("spring.datasource.username","phase8_app");properties.put("spring.datasource.password",env.get("P8_DB_PASSWORD"));properties.put("BACKHAUL_QUOTE_SECRET",env.get("P8_QUOTE_SECRET"));
        properties.put("spring.profiles.active","phase8-evaluation-seed");properties.put("server.port","0");properties.put("server.address","127.0.0.1");properties.put("backhaul.routing.mode","DISABLED");properties.put("backhaul.expiry.enabled","false");
        for(String k:List.of("BACKHAUL_ADMIN_EMAIL","BACKHAUL_ADMIN_PASSWORD","BACKHAUL_ADMIN_PHONE"))properties.put(k,"");
        var environment=new StandardEnvironment();environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);environment.getPropertySources().addFirst(new MapPropertySource("phase8-explicit",properties));
        var app=new SpringApplication(BackhaulConnectApplication.class);app.setEnvironment(environment);app.setRegisterShutdownHook(false);
        try(var ctx=app.run()){
            var writes=ctx.getBean(DomainWrites.class);var jdbc=ctx.getBean(JdbcTemplate.class);var accounts=ctx.getBean(AccountService.class);
            if(jdbc.queryForObject("SELECT COUNT(*) FROM users",Long.class)!=0)throw new IllegalStateException("Already seeded");
            var carriers=new ArrayList<User>();var shippers=new ArrayList<User>();
            for(int i=0;i<20;i++){
                carriers.add(accounts.register("SYNTHETIC Carrier "+i,"carrier"+i+"@phase8.example.invalid","+66812345678",password,"CARRIER"));
                shippers.add(accounts.register("SYNTHETIC Shipper "+i,"shipper"+i+"@phase8.example.invalid","+66812345678",password,"SHIPPER"));
            }
            var hash=ctx.getBean(PasswordHasher.class).hash(password);
            var admin=writes.execute(()->ctx.getBean(AccountRepository.class).save(User.restore(null,"SYNTHETIC Admin","admin@phase8.example.invalid","+66812345678",hash,AccountStatus.ACTIVE,0,Role.ADMINISTRATOR)));
            Instant departure=Instant.now().atOffset(ZoneOffset.UTC).toLocalDate().plusDays(30).atTime(1,0).toInstant(ZoneOffset.UTC);
            for(int i=1;i<=1000;i++){
                int index=i;User carrier=carriers.get((i-1)%20);
                as(carrier,()->{
                    var v=ctx.getBean(VehicleService.class).create("P8-"+index,VehicleType.TRUCK,new Capacity(n("3000"),n("20")),Set.of(CargoCategory.GENERAL,CargoCategory.AGRICULTURAL));
                    String w=index<=20?"1000":index<=100?"900":index<=500?"800":"700";
                    return ctx.getBean(TripService.class).create(v.id(),new TripService.Draft(new Route(point("Origin","18.7","99"),point("Destination","13.7","100.5")),new TimeRange(departure,departure.plusSeconds(14*3600)),new Capacity(n(w),n("5")),n("50"),new PricePolicy(n("100"),n("10")),new OriginalLoad(n("1000"),n("5"))));
                });
            }
            for(int i=1;i<=2000;i++){
                int index=i;User shipper=shippers.get((i-1)%20);
                as(shipper,()->{
                    String w=index<=20?"1000":index<=40?"900":index<=60?"800":index<=80?"700":"300";
                    return ctx.getBean(RequestService.class).create(new ShipmentPlan(new Cargo("SYNTHETIC P8 "+index,CargoCategory.GENERAL,new Capacity(n(w),n("1"))),point("Pickup","18.5","99.1"),point("Dropoff","13.8","100.6"),new PickupWindow(departure,departure.plusSeconds(3*3600),departure.plusSeconds(13*3600)),n("2500"),n("50")));
                });
            }
            var result=new LinkedHashMap<String,Object>();result.put("source","SYNTHETIC_PHASE8");result.put("trips",jdbc.queryForObject("SELECT COUNT(*) FROM backhaul_trips",Long.class));result.put("requests",jdbc.queryForObject("SELECT COUNT(*) FROM shipment_requests",Long.class));result.put("carriers",carriers.size());result.put("shippers",shippers.size());result.put("administrator_id",admin.id());result.put("departure_at",departure.toString());result.put("generated_at",Instant.now().toString());
            System.out.println("P8_MANIFEST="+new ObjectMapper().writeValueAsString(result));
        }
    }
}
