package evaluation;
import static evaluation.Evaluation.*;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.matching.domain.*;
import com.backhaulconnect.shared.domain.*;
import java.nio.file.*;
import java.util.*;

final class SelfTest {
    static int checks;
    static void check(boolean value,String name){checks++;if(!value)throw new AssertionError(name);}
    static String[] t(int id){return new String[]{""+id,"1000","5","3000","20","100","1","50","100","10","GENERAL","0","720"};}
    static String[] r(){return new String[]{"1","300","1","2500","50","GENERAL","0","180","600","1"};}
    static RouteMetrics m(String detour){return new RouteMetrics(SOURCE,NOW,n("100"),n("100").add(n(detour)),n("6000"),List.of(n("600"),n("3000"),n("2400")),null,null);}
    static void run()throws Exception{
        var request=request(r());
        check(select(List.of(),request,new RouteMetrics[0],"FIRST_FEASIBLE").index()==-1,"empty");
        var tooSmall=t(1);tooSmall[1]="299";
        var valid=t(2);
        var cs=List.of(trip(tooSmall),trip(valid));var routes=new RouteMetrics[]{m("5"),m("10")};
        check(select(cs,request,routes,"FIRST_FEASIBLE").index()==1,"skip first ineligible");
        check(select(List.of(trip(tooSmall)),request,new RouteMetrics[]{m("5")},"FIRST_FEASIBLE").index()==-1,"no eligible");
        var numeric=List.of(trip(t(2)),trip(t(10)));
        check(select(numeric,request,new RouteMetrics[]{m("10"),m("1")},"FIRST_FEASIBLE").index()==0,"numeric ascending first eligible rather than best score");
        check(select(numeric,request,new RouteMetrics[]{m("10"),m("1")},"DISTANCE").index()==1,"production distance ranking");
        numeric.getFirst().trip().reserve(request.plan().cargo().capacity(),NOW);
        check(select(numeric,request,new RouteMetrics[]{m("10"),m("1")},"FIRST_FEASIBLE").index()==1,"reserved trip unavailable despite remaining capacity");
        check(select(List.of(trip(t(2)),trip(t(10))),request,new RouteMetrics[]{m("10"),m("1")},"FIRST_FEASIBLE").index()==0,"independent state copy");
        var exact=t(2);exact[1]="300";exact[2]="1";exact[7]="50";exact[8]="2000";exact[9]="10";
        check(select(List.of(trip(exact)),request,new RouteMetrics[]{m("50")},"FIRST_FEASIBLE").index()==0,"exact weight volume budget detour accepted");
        check(select(List.of(trip(exact)),request,new RouteMetrics[]{m("50.001")},"FIRST_FEASIBLE").index()==-1,"detour beyond boundary");
        var time=r();time[7]="10";time[8]="90";
        check(select(List.of(trip(t(2))),request(time),new RouteMetrics[]{m("0")},"FIRST_FEASIBLE").index()==0,"pickup/delivery equality accepted");
        time[7]="9";check(select(List.of(trip(t(2))),request(time),new RouteMetrics[]{m("0")},"FIRST_FEASIBLE").index()==-1,"pickup boundary violated");
        for(String a:ALGORITHMS){
            var fresh=List.of(trip(t(2)),trip(t(10)));
            int x=select(fresh,request,routes,a).index();check(x==select(fresh,request,routes,a).index(),"repeatable "+a);
        }
        var abc=new ArrayList<com.backhaulconnect.matching.domain.MatchingCandidate>();var ms=new ArrayList<RouteMetrics>();
        // Approved A/B/D eligible vectors. C exceeds advertised capacity and is excluded before ranking.
        String[][] vectors={{"1","600","2.4","1750","10"},{"2","375","1.5","1000","10"},{"3","299","1","100","10"},{"4","900","4","1100","10"}};
        String[] detours={"5","20","1","40"};
        for(int i=0;i<vectors.length;i++){var v=vectors[i];var tr=t(Integer.parseInt(v[0]));tr[1]=v[1];tr[2]=v[2];tr[8]=v[3];tr[9]=v[4];abc.add(trip(tr));ms.add(m(detours[i]));}
        var rr=r();rr[2]="1.2";var ar=ms.toArray(RouteMetrics[]::new);
        check(abc.get(select(abc,request(rr),ar,"DISTANCE").index()).trip().id()==1,"A/B/C/D distance A");
        check(abc.get(select(abc,request(rr),ar,"COST").index()).trip().id()==2,"A/B/C/D cost B");
        check(abc.get(select(abc,request(rr),ar,"BALANCED").index()).trip().id()==2,"A/B/C/D balanced B");
        var mm=new MatchMetrics(n("5"),n("10"),n("50"),n("1800"),n("2500"),cap("300","1.2"),cap("600","2.4"));
        check(strategy("DISTANCE").breakdown(mm).distanceDenominatorKm().compareTo(n("50"))==0,"DR07");
        check(strategy("BALANCED").breakdown(mm).distanceDenominatorKm().compareTo(n("10"))==0,"shared minimum");
        check(route(1001,2,3).equals(route(1001,2,3)),"immutable deterministic route");
        check(route(1001,2,3).legDurationsSeconds().stream().reduce(n("0"),java.math.BigDecimal::add).compareTo(route(1001,2,3).newDistanceKm().multiply(n("60")))==0,"leg duration consistency");
        System.out.println("Evaluation self-tests PASS checks="+checks);
        TripFixedSensitivity.selfTest();
        DiagnosticSelfTest.run();
    }
}
