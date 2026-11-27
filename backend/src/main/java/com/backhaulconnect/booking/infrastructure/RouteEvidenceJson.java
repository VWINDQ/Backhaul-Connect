package com.backhaulconnect.booking.infrastructure;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.shared.domain.*;
import org.springframework.stereotype.Component;
import tools.jackson.databind.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.*;
/** Exact schema adapter. Raw evidence is private, never an API view. */
@Component
public final class RouteEvidenceJson {
    private static final DateTimeFormatter TIME=new DateTimeFormatterBuilder().appendInstant(6).toFormatter();
    private final ObjectMapper json;
    public RouteEvidenceJson(ObjectMapper json){this.json=json;}
    private String time(Instant value){return TIME.format(value);}
    private Object geometry(Geometry geometry){return geometry==null?null:Map.of("type","LineString","coordinates",geometry.coordinates());}
    public String encode(RouteEvidence evidence){
        var m=evidence.metrics();var s=m.source();var source=new LinkedHashMap<String,Object>();source.put("kind",s.kind().name());source.put("provider",s.provider());source.put("profile",s.profile());source.put("datasetVersion",s.datasetVersion());source.put("fixtureId",s.fixtureId());
        var data=new LinkedHashMap<String,Object>();data.put("schemaVersion","1.0.0");data.put("source",source);data.put("fixture",s.kind()==RouteSource.Kind.FIXTURE);data.put("computedAt",time(m.computedAt()));data.put("evaluatedAt",time(evidence.evaluatedAt()));data.put("originalDistanceKm",m.originalDistanceKm().toPlainString());data.put("newDistanceKm",m.newDistanceKm().toPlainString());data.put("detourKm",m.detourKm().toPlainString());data.put("originalDurationSeconds",m.originalDurationSeconds().toPlainString());data.put("legDurationsSeconds",m.legDurationsSeconds().stream().map(BigDecimal::toPlainString).toList());data.put("originalGeometry",geometry(m.originalGeometry()));data.put("newGeometry",geometry(m.newGeometry()));
        var e=evidence.etas();data.put("etas",Map.of("pickupStartAt",time(e.pickupStartAt()),"pickupCompleteAt",time(e.pickupCompleteAt()),"dropoffArrivalAt",time(e.dropoffArrivalAt()),"deliveryCompleteAt",time(e.deliveryCompleteAt()),"tripArrivalAt",time(e.tripArrivalAt())));return json.writeValueAsString(data);
    }
    private String text(JsonNode n,String field){var v=n.get(field);if(v==null || !v.isString())throw new IllegalStateException("Invalid stored route evidence");return v.asString();}
    private String nullable(JsonNode n,String field){var v=n.get(field);return v!=null && v.isNull()?null:text(n,field);}
    private Instant instant(JsonNode n,String field){return Checks.timestamp(text(n,field),field);}
    private Geometry geometry(JsonNode n){
        if(n.isNull())return null;if(!text(n,"type").equals("LineString"))throw new IllegalStateException("Invalid geometry type");
        var coordinates=n.get("coordinates");if(coordinates==null || !coordinates.isArray())throw new IllegalStateException("Invalid coordinates");var points=new ArrayList<List<BigDecimal>>();
        for(var point:coordinates){if(!point.isArray())throw new IllegalStateException("Invalid coordinate");var values=new ArrayList<BigDecimal>();for(var value:point){if(!value.isNumber())throw new IllegalStateException("Invalid coordinate value");values.add(new BigDecimal(value.asString()));}points.add(values);}return new Geometry(points);
    }
    public RouteEvidence decode(String stored){
        try{
            var n=json.readTree(stored);var s=n.get("source");var source=new RouteSource(RouteSource.Kind.valueOf(text(s,"kind")),text(s,"provider"),text(s,"profile"),nullable(s,"datasetVersion"),nullable(s,"fixtureId"));
            var legs=n.get("legDurationsSeconds");if(legs==null || !legs.isArray())throw new IllegalStateException("Invalid legs");var durations=new ArrayList<BigDecimal>();for(var value:legs){if(!value.isString())throw new IllegalStateException("Invalid duration");durations.add(new BigDecimal(value.asString()));}
            var metrics=new RouteMetrics(source,instant(n,"computedAt"),new BigDecimal(text(n,"originalDistanceKm")),new BigDecimal(text(n,"newDistanceKm")),new BigDecimal(text(n,"originalDurationSeconds")),durations,geometry(n.get("originalGeometry")),geometry(n.get("newGeometry")));
            var e=n.get("etas");var etas=new RouteEtas(instant(e,"pickupStartAt"),instant(e,"pickupCompleteAt"),instant(e,"dropoffArrivalAt"),instant(e,"deliveryCompleteAt"),instant(e,"tripArrivalAt"));var evidence=new RouteEvidence(metrics,etas,instant(n,"evaluatedAt"));
            if(!n.equals(json.readTree(encode(evidence))))throw new IllegalStateException("Noncanonical or inconsistent route evidence");return evidence;
        }catch(RuntimeException invalid){throw new IllegalStateException("Invalid stored route evidence",invalid);}
    }
}
