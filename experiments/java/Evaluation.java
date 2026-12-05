package evaluation;

import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.impact.domain.*;
import com.backhaulconnect.booking.domain.*;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.matching.domain.*;
import com.backhaulconnect.shipment.domain.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.trip.domain.*;
import com.backhaulconnect.vehicle.domain.*;
import java.io.*;
import java.math.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.util.*;
import java.lang.management.ManagementFactory;

/** Evaluation-only driver: actual production policy, strategies, ranking and state methods. */
public final class Evaluation {
    static final Instant NOW=Instant.parse("2030-01-01T00:00:00Z"), START=Instant.parse("2030-01-08T00:00:00Z");
    static final EligibilityPolicy POLICY=new EligibilityPolicy();
    static final List<String> ALGORITHMS=List.of("FIRST_FEASIBLE","DISTANCE","COST","BALANCED");
    static final RouteSource SOURCE=new RouteSource(RouteSource.Kind.FIXTURE,"phase8-synthetic","SYNTHETIC_ROUTE_METRICS","v1","pair-matrix");
    static volatile long consumed;
    static BigDecimal n(String s){return new BigDecimal(s);}
    static Capacity cap(String w,String v){return new Capacity(n(w),n(v));}
    static Location point(int i){return new Location("SYNTHETIC-"+i,n("13.000000").add(BigDecimal.valueOf(i,6)),n("100.000000"));}
    static User user(long id,Role role){return User.restore(id,"Synthetic "+role,role.name().toLowerCase()+id+"@example.invalid","+66812345678","NOT_A_LOGIN_HASH",AccountStatus.ACTIVE,0,role);}
    static MatchingStrategy strategy(String a){return switch(a){case "DISTANCE"->new DistanceMatchingStrategy();case "COST"->new CostMatchingStrategy();case "BALANCED"->new BalancedMatchingStrategy();default->null;};}
    static long mix(long x){x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;x=(x^(x>>>27))*0x94d049bb133111ebL;return x^(x>>>31);}
    static RouteMetrics route(long seed,long t,long r){
        long h=mix(seed*1000003+t*10007+r*97);
        var original=BigDecimal.valueOf(100000+Math.floorMod(h,200000),3);
        var newer=original.add(BigDecimal.valueOf(Math.floorMod(mix(h),70000)-5000,3));
        var seconds=newer.multiply(n("60"));
        return new RouteMetrics(SOURCE,NOW,original,newer,original.multiply(n("60")),List.of(seconds.multiply(n("0.1")),seconds.multiply(n("0.5")),seconds.multiply(n("0.4"))),null,null);
    }
    static List<String[]> read(Path p)throws IOException{return Files.readAllLines(p).stream().skip(1).map(x->x.split("\t",-1)).toList();}
    record Data(String id,long seed,List<String[]> trips,List<String[]> requests,RouteMetrics[][] routes,String hash){}
    static Data data(Path dir)throws Exception{
        var trips=read(dir.resolve("trips.tsv"));var requests=read(dir.resolve("requests.tsv"));
        long seed=Long.parseLong(dir.getFileName().toString().split("-")[1]);
        var routes=new RouteMetrics[requests.size()][trips.size()];
        var digest=MessageDigest.getInstance("SHA-256");
        for(int r=0;r<requests.size();r++)for(int t=0;t<trips.size();t++){
            var m=route(seed,Long.parseLong(trips.get(t)[0]),Long.parseLong(requests.get(r)[0]));routes[r][t]=m;
            digest.update((requests.get(r)[0]+"\t"+trips.get(t)[0]+"\t"+m.originalDistanceKm()+"\t"+m.newDistanceKm()+"\t"+m.originalDurationSeconds()+"\t"+m.legDurationsSeconds()+"\n").getBytes(StandardCharsets.UTF_8));
        }
        return new Data(dir.getFileName().toString(),seed,trips,requests,routes,HexFormat.of().formatHex(digest.digest()));
    }
    static MatchingCandidate trip(String[] t){
        long id=Long.parseLong(t[0]);var remaining=cap(t[1],t[2]);var maximum=cap(t[3],t[4]);
        var plan=new TripPlan(new Route(point(1),point(2)),new TimeRange(START.plusSeconds(Long.parseLong(t[11])*60),START.plusSeconds((Long.parseLong(t[11])+Long.parseLong(t[12]))*60)),remaining,n(t[7]),new PricePolicy(n(t[8]),n(t[9])),new OriginalLoad(t[5].isEmpty()?null:n(t[5]),t[6].isEmpty()?null:n(t[6])),maximum);
        return new MatchingCandidate(new BackhaulTrip(id,id,plan,remaining,TripStatus.OPEN,0,0),new Vehicle(id,1,"SYNTHETIC-"+id,VehicleType.TRUCK,maximum,Set.of(CargoCategory.valueOf(t[10])),true,0,0),user(1,Role.CARRIER));
    }
    static ShipmentRequest request(String[] r){
        return new ShipmentRequest(Long.parseLong(r[0]),2,new ShipmentPlan(new Cargo("SYNTHETIC",CargoCategory.valueOf(r[5]),cap(r[1],r[2])),point(3),point(4),new PickupWindow(START.plusSeconds(Long.parseLong(r[6])*60),START.plusSeconds(Long.parseLong(r[7])*60),START.plusSeconds(Long.parseLong(r[8])*60)),n(r[3]),n(r[4])),RequestStatus.OPEN,0,0);
    }
    static String reason(MatchingCandidate c,ShipmentRequest r,RouteMetrics route){
        var t=c.trip();var cargo=r.plan().cargo();
        if(!t.isOpenAt(NOW))return "UNAVAILABLE";
        if(!c.vehicle().supports(cargo.category()))return "CARGO";
        if(t.remaining().weightKg().compareTo(cargo.capacity().weightKg())<0)return "WEIGHT";
        if(t.remaining().volumeM3().compareTo(cargo.capacity().volumeM3())<0)return "VOLUME";
        if(route.detourKm().compareTo(t.plan().maxDetourKm().min(r.plan().maxDetourKm()))>0)return "DETOUR";
        if(POLICY.amount(t,route).compareTo(r.plan().budgetThb())>0)return "BUDGET";
        try{new TimeWindowEvaluator().evaluate(t,r,route);return "OTHER";}catch(DomainFailure f){return "TIME";}
    }
    static MatchResult evaluate(MatchingCandidate c,ShipmentRequest r,RouteMetrics route,MatchingStrategy s){
        POLICY.basic(c.trip(),r,c.vehicle(),c.carrier(),user(2,Role.SHIPPER),NOW,false);
        var evidence=POLICY.evaluate(c.trip(),r,route,NOW);var t=c.trip();
        var cost=POLICY.amount(t,route);
        var m=new MatchMetrics(route.detourKm(),t.plan().maxDetourKm().min(r.plan().maxDetourKm()),r.plan().maxDetourKm(),cost,r.plan().budgetThb(),r.plan().cargo().capacity(),t.remaining());
        // FF never calls a score function. MatchResult is used only by the ranked production strategies.
        return s==null?null:new MatchResult(c,new FreightQuote(cost,NOW,0,0,0,t.plan().price(),evidence),m,s.type(),s.calculateScore(m),s.breakdown(m));
    }
    record Selection(int index,int scanned,int eligible,Map<String,Long> rejected){}
    static Selection select(List<MatchingCandidate> candidates,ShipmentRequest r,RouteMetrics[] routes,String algorithm){
        var s=strategy(algorithm);var ranked=new ArrayList<MatchResult>();int chosen=-1,scanned=0,eligible=0;var rejected=new TreeMap<String,Long>();
        for(int i=0;i<candidates.size();i++){
            scanned++;
            try{
                var result=evaluate(candidates.get(i),r,routes[i],s);eligible++;
                if(s==null){chosen=i;break;}ranked.add(result);
            }catch(DomainFailure failure){
                if(!Set.of("INVALID_STATE","VALIDATION_ERROR").contains(failure.code()))throw failure;
                rejected.merge(reason(candidates.get(i),r,routes[i]),1L,Long::sum);
            }
        }
        if(s!=null&&!ranked.isEmpty()){
            ranked.sort(MatchResult.RANKING);long id=ranked.getFirst().tripId();
            for(int i=0;i<candidates.size();i++)if(candidates.get(i).trip().id()==id){chosen=i;break;}
        }
        consumed^=chosen+eligible;
        return new Selection(chosen,scanned,eligible,rejected);
    }
    static boolean initiallyEligible(Data d,int r){
        return select(d.trips.stream().map(Evaluation::trip).toList(),request(d.requests.get(r)),d.routes[r],"FIRST_FEASIBLE").index>=0;
    }
    static BigDecimal percent(BigDecimal a,BigDecimal b){return a.divide(b,MathContext.DECIMAL128).multiply(n("100"));}
    static String text(Object x){return x==null?"":x.toString();}
    static void row(PrintWriter w,Object... values){w.println(String.join(",",Arrays.stream(values).map(Evaluation::text).toList()));}
    static void allocate(Data d,String alg,Path output)throws Exception{
        String id=d.id+"-"+alg;Path run=Files.createDirectory(output.resolve(id));
        Instant started=Instant.now();
        try(var req=new PrintWriter(Files.newBufferedWriter(run.resolve("requests.csv")));var alloc=new PrintWriter(Files.newBufferedWriter(run.resolve("allocations.csv")));var rejects=new PrintWriter(Files.newBufferedWriter(run.resolve("rejections.csv")))){
            row(req,"run_id","request_id","outcome","trip_id","scanned","eligible_visited","elapsed_ns","initially_eligible");
            row(alloc,"run_id","request_id","trip_id","detour_km","original_km","new_km","freight_thb","weight_share_pct","volume_share_pct","weight_utilization_pct","volume_utilization_pct","modeled_cost_saving_thb","modeled_co2_avoided_kg");
            row(rejects,"run_id","reason","count");
            var candidates=d.trips.stream().map(Evaluation::trip).toList();
            boolean[] initial=new boolean[d.requests.size()];for(int r=0;r<initial.length;r++)initial[r]=initiallyEligible(d,r);
            int matched=0,initialNo=0,consumedCount=0;long total=0;var rejections=new TreeMap<String,Long>();
            for(int r=0;r<d.requests.size();r++){
                var request=request(d.requests.get(r));long start=System.nanoTime();
                var selection=select(candidates,request,d.routes[r],alg);
                var reason=selection.index<0?(initial[r]?"CONSUMED":"INITIAL_NO_ELIGIBLE"):"ALLOCATED";
                if(selection.index>=0){
                    var c=candidates.get(selection.index);var route=d.routes[r][selection.index];
                    evaluate(c,request,route,null);request.markPending(NOW);
                    POLICY.basic(c.trip(),request,c.vehicle(),c.carrier(),user(2,Role.SHIPPER),NOW,true);
                    POLICY.evaluate(c.trip(),request,route,NOW);c.trip().reserve(request.plan().cargo().capacity(),NOW);request.markBooked(NOW);
                }
                long elapsed=System.nanoTime()-start;total+=elapsed;
                selection.rejected.forEach((k,v)->rejections.merge(k,v,Long::sum));
                row(req,id,request.id(),reason,selection.index<0?null:candidates.get(selection.index).trip().id(),selection.scanned,selection.eligible,elapsed,initial[r]);
                if(selection.index<0){if(initial[r])consumedCount++;else initialNo++;continue;}
                matched++;var c=candidates.get(selection.index);var t=c.trip();var route=d.routes[r][selection.index];var cargo=request.plan().cargo().capacity();
                var price=POLICY.amount(t,route);boolean baseline=d.requests.get(r)[9].equals("1");
                var impactBaseline=baseline?new ImpactBaseline(n("1000"),n("60"),n("0.20"),n("0.20"),n("0.30"),"HYPOTHETICAL","HYPOTHETICAL","Illustrative sensitivity inputs; not measured transport/emissions", "SYNTHETIC"):null;
                // Pure calculator reuse; this is a modeled allocation sample, NOT an actual delivered booking.
                var impactInput=new BookingInputSnapshot(1,2,VehicleType.TRUCK,t.plan(),request.plan());
                var sample=new ImpactSample(t.id(),2,impactInput,route,price,impactBaseline);
                var impact=new ImpactCalculator().summarize(new ImpactRepository.Snapshot(List.of(sample),null,null,Map.of())).metrics();
                BigDecimal costSaving=impact.estimatedCostSavingsThb(),co2=impact.estimatedCo2AvoidedKg();
                row(alloc,id,request.id(),t.id(),route.detourKm(),route.originalDistanceKm(),route.newDistanceKm(),price,percent(cargo.weightKg(),t.plan().advertised().weightKg()),percent(cargo.volumeM3(),t.plan().advertised().volumeM3()),t.plan().originalLoad().weightKg()==null?null:percent(t.plan().originalLoad().weightKg().add(cargo.weightKg()),t.plan().vehicleMaximum().weightKg()),t.plan().originalLoad().volumeM3()==null?null:percent(t.plan().originalLoad().volumeM3().add(cargo.volumeM3()),t.plan().vehicleMaximum().volumeM3()),costSaving,co2);
            }
            rejections.forEach((k,v)->row(rejects,id,k,v));
            // Summary is structured JSON without external parser/library dependency.
            String summary="{\"run_id\":\""+id+"\",\"dataset_id\":\""+d.id+"\",\"strategy\":\""+alg+"\",\"route_sha256\":\""+d.hash+"\",\"requests\":"+d.requests.size()+",\"trips\":"+d.trips.size()+",\"matched\":"+matched+",\"initial_no_eligible\":"+initialNo+",\"consumed\":"+consumedCount+",\"recommendation_available_initially\":"+(initial.length-initialNo)+",\"total_ns\":"+total+",\"started_at\":\""+started+"\",\"ended_at\":\""+Instant.now()+"\",\"status\":\"COMPLETE\",\"mode\":\"A\",\"route_provenance\":\"SYNTHETIC_ROUTE_METRICS\",\"impact_provenance\":\"HYPOTHETICAL_SENSITIVITY_ASSUMPTIONS_NOT_MEASURED\"}\n";
            Files.writeString(run.resolve("summary.json"),summary);
        }catch(Exception e){Files.writeString(run.resolve("failure.txt"),e.getClass().getName()+"\n");throw e;}
    }
    static long gcCount(){return ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(x->Math.max(0,x.getCollectionCount())).sum();}
    static void benchmark(int fork,Path output)throws Exception{
        try(var w=new PrintWriter(Files.newBufferedWriter(output))){
            row(w,"fork","iteration","warmup","strategy","entering","scanned","eligible_visited","elapsed_ns","gc_before","gc_after");
            for(int count:List.of(20,100,500,1000)){
                var ts=new ArrayList<String[]>();for(int i=1;i<=count;i++)ts.add(new String[]{""+i,"1000","5","3000","20","100","1","50","100","10","GENERAL","0","720"});
                var rs=new String[]{"1","300","1","2500","50","GENERAL","0","180","600","1"};
                var routes=new RouteMetrics[count];for(int i=0;i<count;i++)routes[i]=route(1001,i+1,1);
                for(int iteration=-8;iteration<30;iteration++){
                    for(int a=0;a<4;a++){
                        var algorithm=ALGORITHMS.get(Math.floorMod(a+iteration+fork,4));
                        var candidates=ts.stream().map(Evaluation::trip).toList();var request=request(rs);
                        long before=gcCount(),start=System.nanoTime();var selected=select(candidates,request,routes,algorithm);long elapsed=System.nanoTime()-start;
                        row(w,fork,iteration,iteration<0,algorithm,count,selected.scanned,selected.eligible,elapsed,before,gcCount());
                    }
                }
            }
        }
    }
    public static void main(String[] args)throws Exception{
        switch(args[0]){
            case "allocate"->{Path input=Path.of(args[1]),output=Path.of(args[2]);for(Path dir:Files.list(input).filter(Files::isDirectory).sorted().toList()){
                Data d=data(dir);for(String a:ALGORITHMS){allocate(d,a,output);System.out.println(d.id+" "+a+" COMPLETE");}
            }}
            case "benchmark"->benchmark(Integer.parseInt(args[1]),Path.of(args[2]));
            case "test"->SelfTest.run();
            default->throw new IllegalArgumentException("Unknown evaluation mode");
        }
    }
}
