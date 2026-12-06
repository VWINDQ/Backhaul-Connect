package evaluation;

import java.nio.file.*;
import java.util.*;
import jdk.jfr.consumer.*;
import tools.jackson.databind.ObjectMapper;

/** Export exception types and application frame names only. Raw JFR remains private/ignored. */
public final class JfrSummary {
    public static void main(String[] args)throws Exception {
        var classes=new TreeMap<String,Long>();var relevant=new ArrayList<Map<String,Object>>();
        try(var file=new RecordingFile(Path.of(args[0]))) {
            while(file.hasMoreEvents()) {
                var e=file.readEvent();if(!e.getEventType().getName().equals("jdk.JavaExceptionThrow"))continue;
                String type=e.getClass("thrownClass").getName();classes.merge(type,1L,Long::sum);
                var stack=e.getStackTrace();if(stack==null)continue;
                var frames=stack.getFrames().stream().map(f->f.getMethod().getType().getName()+"."+f.getMethod().getName())
                    .filter(s->s.startsWith("com.backhaulconnect.routing.infrastructure.")).toList();
                if(!frames.isEmpty())relevant.add(Map.of("utc",e.getStartTime().toString(),"exception_class",type,"routing_frames",frames));
            }
        }
        var summary=Map.of("exception_class_counts",classes,"routing_stack_events",relevant,"limitations","Thrown/handled JFR exceptions are not failures by themselves. Correlate with adapter failures and complete response observations; no exception messages or arbitrary stack frames exported.");
        Files.writeString(Path.of(args[1]),new ObjectMapper().writeValueAsString(summary)+"\n");
    }
}
