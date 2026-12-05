package evaluation;

import static evaluation.Evaluation.*;
import com.backhaulconnect.booking.domain.validation.RouteMetrics;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Separately identified model S1. Original v1 recipe/runs stay byte-identical. */
public final class TripFixedSensitivity {
    static RouteMetrics fixedRoute(long seed,long t,long r) {
        var pair=route(seed,t,r);
        var original=route(seed,t,0).originalDistanceKm();
        // Retain the EXACT signed pair increment (including negative values), not clamped detour.
        var newer=original.add(pair.newDistanceKm().subtract(pair.originalDistanceKm()));
        var seconds=newer.multiply(n("60"));
        return new RouteMetrics(SOURCE,NOW,original,newer,original.multiply(n("60")),
            List.of(seconds.multiply(n("0.1")),seconds.multiply(n("0.5")),seconds.multiply(n("0.4"))),null,null);
    }
    static void selfTest() {
        for(long seed:List.of(1001L,1010L)) for(long t:List.of(1L,500L)) {
            var first=fixedRoute(seed,t,1);
            for(long r=2;r<=50;r++) {
                var old=route(seed,t,r);var fixed=fixedRoute(seed,t,r);
                if(!first.originalDistanceKm().equals(fixed.originalDistanceKm()) || !first.originalDurationSeconds().equals(fixed.originalDurationSeconds()))throw new AssertionError("Trip baseline varies with request");
                if(old.newDistanceKm().subtract(old.originalDistanceKm()).compareTo(fixed.newDistanceKm().subtract(fixed.originalDistanceKm()))!=0)throw new AssertionError("Signed pair increment changed");
                if(old.detourKm().compareTo(fixed.detourKm())!=0)throw new AssertionError("Detour changed");
                if(fixed.legDurationsSeconds().stream().reduce(BigDecimal.ZERO,BigDecimal::add).compareTo(fixed.newDistanceKm().multiply(n("60")))!=0)throw new AssertionError("Leg arithmetic changed");
            }
        }
        if(route(1001,1,1).originalDistanceKm().equals(route(1001,1,2).originalDistanceKm()))throw new AssertionError("Original inconsistency negative control failed");
        System.out.println("Trip-fixed sensitivity self-tests PASS: 196 pairs, invariant baseline/signed increment/detour/leg arithmetic + original negative control");
    }
    public static void main(String[] args)throws Exception {
        Path input=Path.of(args[0]),output=Path.of(args[1]);
        try(var quality=new java.io.PrintWriter(Files.newBufferedWriter(output.resolve("route-consistency.csv")))) {
            row(quality,"dataset_id","trip_id","request_count","v1_distinct_original_distances","v1_min_original_km","v1_max_original_km","s1_original_km");
            for(Path dir:Files.list(input).filter(Files::isDirectory).sorted().toList()) {
                var d=data(dir);var routes=new RouteMetrics[d.requests().size()][d.trips().size()];
                var digest=MessageDigest.getInstance("SHA-256");
                for(int r=0;r<d.requests().size();r++) for(int t=0;t<d.trips().size();t++) {
                    var m=fixedRoute(d.seed(),Long.parseLong(d.trips().get(t)[0]),Long.parseLong(d.requests().get(r)[0]));routes[r][t]=m;
                    if(r>0 && (!m.originalDistanceKm().equals(routes[0][t].originalDistanceKm()) || !m.originalDurationSeconds().equals(routes[0][t].originalDurationSeconds())))throw new AssertionError("S1 baseline consistency failure");
                    var old=d.routes()[r][t];
                    if(old.newDistanceKm().subtract(old.originalDistanceKm()).compareTo(m.newDistanceKm().subtract(m.originalDistanceKm()))!=0 || old.detourKm().compareTo(m.detourKm())!=0)throw new AssertionError("S1 signed-increment/detour preservation failure");
                    digest.update((d.requests().get(r)[0]+"\t"+d.trips().get(t)[0]+"\t"+m.originalDistanceKm()+"\t"+m.newDistanceKm()+"\t"+m.originalDurationSeconds()+"\t"+m.legDurationsSeconds()+"\n").getBytes(StandardCharsets.UTF_8));
                }
                for(int t=0;t<d.trips().size();t++) {
                    var originals=new TreeSet<BigDecimal>();for(int r=0;r<d.requests().size();r++)originals.add(d.routes()[r][t].originalDistanceKm());
                    row(quality,d.id(),d.trips().get(t)[0],d.requests().size(),originals.size(),originals.first(),originals.last(),routes[0][t].originalDistanceKm());
                }
                var fixed=new Data(d.id(),d.seed(),d.trips(),d.requests(),routes,HexFormat.of().formatHex(digest.digest()));
                for(String a:ALGORITHMS){
                    allocate(fixed,a,output);
                    Path summary=output.resolve(d.id()+"-"+a).resolve("summary.json");
                    var mapper=new tools.jackson.databind.ObjectMapper();
                    var node=(tools.jackson.databind.node.ObjectNode)mapper.readTree(Files.readString(summary));
                    node.put("model_id","S1_TRIP_FIXED_ORIGINAL_V1_SIGNED_INCREMENT");
                    node.put("primary_run_replaced",false);
                    Files.writeString(summary,mapper.writeValueAsString(node)+"\n");
                    System.out.println("S1 "+d.id()+" "+a+" COMPLETE");
                }
            }
        }
    }
}
