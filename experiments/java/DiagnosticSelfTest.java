package evaluation;

import com.backhaulconnect.routing.infrastructure.*;
import com.backhaulconnect.shared.domain.*;
import com.sun.net.httpserver.HttpServer;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicReference;
import tools.jackson.databind.ObjectMapper;

/** Fault controls validate observer categories, never pooled with normally responding cohorts. */
final class DiagnosticSelfTest {
    static Location p(String x){return new Location("SYNTHETIC",new BigDecimal(x),new BigDecimal("100"));}
    static void run()throws Exception {
        var mode=new AtomicReference<>("normal");
        var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/",e->{
            try {
                int count=e.getRequestURI().getPath().split(";").length;
                String json=count==2?"{\"code\":\"Ok\",\"waypoints\":[{\"location\":[100,13]},{\"location\":[100,14]}],\"routes\":[{\"distance\":100000,\"duration\":6000,\"legs\":[{\"distance\":100000,\"duration\":6000}]}]}":"{\"code\":\"Ok\",\"waypoints\":[{\"location\":[100,13]},{\"location\":[100,14]},{\"location\":[100,15]},{\"location\":[100,16]}],\"routes\":[{\"distance\":105000,\"duration\":6300,\"legs\":[{\"distance\":10500,\"duration\":630},{\"distance\":52500,\"duration\":3150},{\"distance\":42000,\"duration\":2520}]}]}";
                if(mode.get().equals("malformed"))json="{broken-json";
                byte[] body=json.getBytes(StandardCharsets.UTF_8);
                if(mode.get().equals("timeout"))Thread.sleep(300); // Explicit provider fault stimulus, not race concealment.
                e.getResponseHeaders().set("Content-Type","application/json");e.sendResponseHeaders(200,body.length);
                e.getResponseBody().write(body,0,mode.get().equals("truncated")?5:body.length);
            }catch(Exception expectedProviderDisconnect) {}finally{e.close();}
        });
        server.start();
        try {
            for(String scenario:java.util.List.of("normal","malformed","truncated","timeout")) {
                mode.set(scenario);
                var props=new RoutingProperties(RoutingProperties.Mode.LIVE,"http://127.0.0.1:"+server.getAddress().getPort(),"driving",100,100,1000,2000000,0,4,1000,0,"unused");
                try(var adapter=new OsrmRoutingService(props,new ObjectMapper(),Clock.systemUTC())) {
                    var observed=DiagnosticBackend.observe(adapter);
                    try {
                        observed.compare(p("13"),p("14"),p("15"),p("16"));
                        if(!scenario.equals("normal"))throw new AssertionError("Fault hidden: "+scenario);
                    }catch(DomainFailure f) {
                        if(scenario.equals("normal") || !f.code().equals("ROUTING_UNAVAILABLE"))throw new AssertionError("Adapter behavior changed",f);
                    }
                }
            }
            if(DiagnosticBackend.COUNTERS.comparisons.get()!=4 || DiagnosticBackend.COUNTERS.unavailable.get()!=3)throw new AssertionError("Observer failed to retain fault outcomes");
            if(DiagnosticBackend.COUNTERS.completedBodies.get()<3 || DiagnosticBackend.COUNTERS.bodyErrors.get()<1)throw new AssertionError("Completion/error observation missing");
            System.out.println("Diagnostic observer self-tests PASS: normal/malformed/truncated/timeout; actual adapter and security-free local control only");
        }finally{server.stop(0);}
    }
}
