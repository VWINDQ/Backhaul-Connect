package evaluation;

import com.backhaulconnect.BackhaulConnectApplication;
import com.backhaulconnect.booking.domain.validation.RouteMetrics;
import com.backhaulconnect.booking.domain.validation.RoutingService;
import com.backhaulconnect.routing.infrastructure.OsrmRoutingService;
import com.backhaulconnect.shared.domain.Location;
import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import javax.net.ssl.*;
import jdk.jfr.Recording;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

/** Evaluation-only observation of the actual adapter. Never included in the application JAR.
 * The delegate HttpClient, requests, handlers, limits, futures and exceptions are unchanged.
 * Reflection installs an observing delegate in this process only; no retry or response substitution.
 */
public final class DiagnosticBackend {
    static final ObjectMapper JSON = new ObjectMapper();
    static final Counters COUNTERS = new Counters();
    static Path snapshot;
    static Path failures;
    static final ThreadLocal<List<Attempt>> CURRENT = new ThreadLocal<>();

    static final class Counters {
        final AtomicLong comparisons = new AtomicLong(), completedComparisons = new AtomicLong(), unavailable = new AtomicLong(), requests = new AtomicLong();
        final AtomicLong httpErrors = new AtomicLong(), completedBodies = new AtomicLong(), bodyErrors = new AtomicLong();
        final AtomicLong lengthMismatches = new AtomicLong(), receivedBytes = new AtomicLong(), successfulFutures = new AtomicLong();
        final ConcurrentMap<String, AtomicLong> exceptions = new ConcurrentHashMap<>();
        Map<String, Object> values() {
            var m = new TreeMap<String, Object>();
            m.put("comparisons", comparisons.get()); m.put("completed_comparisons",completedComparisons.get()); m.put("unavailable", unavailable.get()); m.put("requests", requests.get());
            m.put("http_errors", httpErrors.get()); m.put("completed_bodies", completedBodies.get()); m.put("body_errors", bodyErrors.get());
            m.put("length_mismatches", lengthMismatches.get()); m.put("received_bytes", receivedBytes.get()); m.put("successful_futures", successfulFutures.get());
            var types = new TreeMap<String, Long>(); exceptions.forEach((k,v) -> types.put(k,v.get())); m.put("exception_classes",types);
            return m;
        }
    }
    static List<String> types(Throwable t) {
        var result = new ArrayList<String>();
        for (int i=0; t!=null && i<8; i++,t=t.getCause()) result.add(t.getClass().getName());
        return result;
    }
    static void exception(Throwable t) {
        for (String type:types(t)) COUNTERS.exceptions.computeIfAbsent(type,k->new AtomicLong()).incrementAndGet();
    }
    static final class Attempt {
        final long started = System.nanoTime();
        volatile int status;
        volatile long declared = -1, received, headerNs, completionNs;
        volatile boolean complete;
        volatile List<String> errors = List.of();
        Map<String,Object> values() {
            return Map.of("status",status,"declared_bytes",declared,"received_bytes",received,"on_complete",complete,
                    "header_ms",headerNs/1e6,"completion_ms",completionNs/1e6,"exception_classes",errors);
        }
    }
    static final class ObservedClient extends HttpClient {
        final HttpClient delegate;
        ObservedClient(HttpClient delegate) {this.delegate=delegate;}
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request,HttpResponse.BodyHandler<T> handler) {
            var attempt = new Attempt(); COUNTERS.requests.incrementAndGet();
            var current = CURRENT.get(); if(current!=null) current.add(attempt);
            HttpResponse.BodyHandler<T> observed = info -> {
                attempt.status=info.statusCode(); attempt.declared=info.headers().firstValueAsLong("Content-Length").orElse(-1);
                attempt.headerNs=System.nanoTime()-attempt.started;
                if(info.statusCode()!=200) COUNTERS.httpErrors.incrementAndGet();
                var subscriber=handler.apply(info);
                return new HttpResponse.BodySubscriber<T>() {
                    public CompletionStage<T> getBody() {return subscriber.getBody();}
                    public void onSubscribe(Flow.Subscription s) {subscriber.onSubscribe(s);}
                    public void onNext(List<ByteBuffer> items) {
                        long n=items.stream().mapToLong(ByteBuffer::remaining).sum();
                        attempt.received+=n; COUNTERS.receivedBytes.addAndGet(n); subscriber.onNext(items);
                    }
                    public void onError(Throwable e) {
                        COUNTERS.bodyErrors.incrementAndGet(); attempt.errors=types(e); exception(e); subscriber.onError(e);
                    }
                    public void onComplete() {
                        attempt.complete=true; COUNTERS.completedBodies.incrementAndGet();
                        if(attempt.declared>=0 && attempt.declared!=attempt.received) COUNTERS.lengthMismatches.incrementAndGet();
                        subscriber.onComplete();
                    }
                };
            };
            // Return the ORIGINAL future. Observation cannot convert failure to success or delay completion.
            var future=delegate.sendAsync(request,observed);
            future.whenComplete((r,e)->{attempt.completionNs=System.nanoTime()-attempt.started;
                if(e==null) COUNTERS.successfulFutures.incrementAndGet(); else {attempt.errors=types(e);exception(e);}});
            return future;
        }
        public <T> HttpResponse<T> send(HttpRequest r,HttpResponse.BodyHandler<T> h)throws IOException,InterruptedException {return delegate.send(r,h);}
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r,HttpResponse.BodyHandler<T> h,HttpResponse.PushPromiseHandler<T> p) {return delegate.sendAsync(r,h,p);}
        public Optional<CookieHandler> cookieHandler(){return delegate.cookieHandler();}
        public Optional<Duration> connectTimeout(){return delegate.connectTimeout();}
        public Redirect followRedirects(){return delegate.followRedirects();}
        public Optional<ProxySelector> proxy(){return delegate.proxy();}
        public SSLContext sslContext(){return delegate.sslContext();}
        public SSLParameters sslParameters(){return delegate.sslParameters();}
        public Optional<Authenticator> authenticator(){return delegate.authenticator();}
        public Version version(){return delegate.version();}
        public Optional<Executor> executor(){return delegate.executor();}
        public void shutdownNow(){delegate.shutdownNow();}
        public void shutdown(){delegate.shutdown();}
        public boolean isTerminated(){return delegate.isTerminated();}
        public boolean awaitTermination(Duration d)throws InterruptedException{return delegate.awaitTermination(d);}
        public void close(){delegate.close();}
    }
    static RoutingService observe(OsrmRoutingService adapter)throws ReflectiveOperationException {
        var field=OsrmRoutingService.class.getDeclaredField("client"); field.setAccessible(true);
        field.set(adapter,new ObservedClient((HttpClient)field.get(adapter)));
        return (origin,pickup,dropoff,destination)->{
            long id=COUNTERS.comparisons.incrementAndGet(), start=System.nanoTime(); var attempts=new ArrayList<Attempt>(); CURRENT.set(attempts);
            try {return adapter.compare(origin,pickup,dropoff,destination);}
            catch(RuntimeException e) {
                COUNTERS.unavailable.incrementAndGet();
                var row=new LinkedHashMap<String,Object>(); row.put("comparison",id);row.put("elapsed_ms",(System.nanoTime()-start)/1e6);
                row.put("exception_classes",types(e));row.put("attempts",attempts.stream().map(Attempt::values).toList());
                // No messages, coordinates, request URI, headers, body, users, traces, sessions or quote data.
                synchronized(COUNTERS) {if(failures!=null) try {Files.writeString(failures,JSON.writeValueAsString(row)+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);}catch(IOException io){throw new IllegalStateException("Diagnostic failure output unavailable",io);}}
                throw e;
            } finally {CURRENT.remove();COUNTERS.completedComparisons.incrementAndGet();}
        };
    }
    @Configuration(proxyBeanMethods=false)
    static class ObservationConfig {
        @Bean static BeanPostProcessor routingObserver() {
            return new BeanPostProcessor() {
                public Object postProcessAfterInitialization(Object bean,String name) {
                    if(bean instanceof OsrmRoutingService adapter) try{return observe(adapter);}catch(ReflectiveOperationException e){throw new IllegalStateException("Evaluation observer installation failed",e);}
                    return bean;
                }
            };
        }
    }
    public static void main(String[] args)throws Exception {
        if(args.length!=3 || !"SYNTHETIC_ONLY".equals(System.getenv("P8_DIAGNOSTIC_MARKER"))) throw new IllegalArgumentException("Explicit local diagnostic marker/output required");
        if(!"http://127.0.0.1:8096".equals(System.getenv("BACKHAUL_ROUTING_BASE_URL")))throw new IllegalArgumentException("Loopback provider required");
        snapshot=Path.of(args[0]);failures=Path.of(args[1]);
        try(var recording=new Recording()) {
            recording.setDestination(Path.of(args[2]));
            recording.setDumpOnExit(true);
            recording.enable("jdk.JavaExceptionThrow").withStackTrace();recording.start();
            var app=new SpringApplication(BackhaulConnectApplication.class,ObservationConfig.class);
            var context=app.run();
            var timer=Executors.newSingleThreadScheduledExecutor();
            Runnable save=()->{try {Path temp=snapshot.resolveSibling(snapshot.getFileName()+".tmp");Files.writeString(temp,JSON.writeValueAsString(COUNTERS.values()));Files.move(temp,snapshot,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(IOException e){throw new IllegalStateException("Diagnostic snapshot failed",e);}};
            timer.scheduleAtFixedRate(save,0,200,TimeUnit.MILLISECONDS);
            // JFR's own JVM hook owns stop/dump. A second hook racing stop()/dump() can find a
            // STOPPED/CLOSED recording and lose the export. Snapshot and context cleanup are separate.
            Runtime.getRuntime().addShutdownHook(new Thread(()->{timer.shutdown();try{timer.awaitTermination(2,TimeUnit.SECONDS);save.run();}catch(Exception e){System.err.println("Diagnostic shutdown failure: "+e.getClass().getName());}context.close();}));
            // Spring's server keeps the process alive; recording is retained until the shutdown hook.
            new CountDownLatch(1).await();
        }
    }
}
