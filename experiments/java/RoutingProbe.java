package evaluation;

import com.backhaulconnect.routing.infrastructure.*;
import com.backhaulconnect.shared.domain.*;
import tools.jackson.databind.ObjectMapper;
import java.io.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import jdk.jfr.*;
import jdk.jfr.consumer.*;

/** Separate exception-diagnostic exercise of actual adapter; no users/DB/secrets, not a latency benchmark. */
public final class RoutingProbe {
    public static void main(String[] args)throws Exception{
        int count=Integer.parseInt(args[0]);if(count<1||count>10000)throw new IllegalArgumentException("Probe bound1–10000");Path out=Path.of(args[1]),privateJfr=Path.of(args[2]);
        var properties=new RoutingProperties(RoutingProperties.Mode.LIVE,"http://127.0.0.1:8096","driving",2000,5000,15000,2000000,0,4,1000,0,"routing/phase5-demo.json");
        var events=new ArrayList<String>();var classes=new TreeMap<String,Long>();var messages=new TreeMap<String,Long>();
        try(var recording=new Recording();var adapter=new OsrmRoutingService(properties,new ObjectMapper(),Clock.systemUTC())){
            recording.enable("jdk.JavaExceptionThrow").withStackTrace();recording.start();
            for(int i=0;i<count;i++){
                var start=Instant.now();String status="OK",failure="";
                try{adapter.compare(p("18.7","99"),p("18.5","99.1"),p("13.8","100.6"),p("13.7","100.5"));}
                catch(DomainFailure f){status="UNAVAILABLE";failure=f.getClass().getName()+":"+f.code();}
                events.add(i+","+start+","+Instant.now()+","+status+","+failure);
            }
            recording.stop();recording.dump(privateJfr);
        }
        try(var recording=new RecordingFile(privateJfr)){
            while(recording.hasMoreEvents()){
                var event=recording.readEvent();if(!event.getEventType().getName().equals("jdk.JavaExceptionThrow"))continue;
                String name=event.getClass("thrownClass").getName();classes.merge(name,1L,Long::sum);
                String message=event.getString("message");
                // No authentication or DB is used; still export class counts only, not arbitrary exception text.
                if(message!=null&&(name.startsWith("java.net.")||name.startsWith("java.io.")))messages.merge(name,1L,Long::sum);
            }
        }
        Files.writeString(out.resolve("comparisons.csv"),"iteration,started_at,ended_at,status,exception_type_and_code\n"+String.join("\n",events)+"\n");
        var summary=new LinkedHashMap<String,Object>();summary.put("comparisons",count);summary.put("unavailable",events.stream().filter(e->e.contains(",UNAVAILABLE,")).count());summary.put("exception_class_counts",classes);summary.put("transport_exception_class_counts",messages);summary.put("limitations","Separate JFR-instrumented diagnostic, not NFR latency evidence. Internal exception events may be handled normally; class counts alone do not establish the cause of http-v3 partial response. No retries or production changes; no auth/session/password/quote values.");
        Files.writeString(out.resolve("probe-summary.json"),new ObjectMapper().writeValueAsString(summary)+"\n");
    }
    static Location p(String lat,String lon){return new Location("SYNTHETIC_PROBE",new BigDecimal(lat),new BigDecimal(lon));}
}
