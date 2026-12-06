package evaluation;

import java.nio.file.*;
import java.util.concurrent.CountDownLatch;
import jdk.jfr.*;

/** Tiny lifecycle-only subprocess, not an application/performance cohort or request retry. */
public final class JfrShutdownControl {
    @Name("evaluation.ShutdownMarker")
    static class Marker extends Event {int value;}
    public static void main(String[] args)throws Exception {
        String mode=args[0];Path out=Path.of(args[1]),state=Path.of(args[2]);var r=new Recording();
        if(mode.equals("fixed")){r.setDestination(out);r.setDumpOnExit(true);}
        r.enable("evaluation.ShutdownMarker");r.start();var marker=new Marker();marker.value=42;marker.commit();
        Runtime.getRuntime().addShutdownHook(new Thread(()->{
            String before=r.getState().name(),error="";
            try{if(mode.equals("legacy")){r.stop();r.dump(out);}}catch(Exception e){error=e.getClass().getName();}
            try{Files.writeString(state,"{\"mode\":\""+mode+"\",\"state_before\":\""+before+"\",\"state_after\":\""+r.getState()+"\",\"exception_class\":\""+error+"\"}\n");}catch(Exception e){throw new IllegalStateException("Control state export failed",e);}
        }));
        System.out.println("READY");System.out.flush();new CountDownLatch(1).await();
    }
}
