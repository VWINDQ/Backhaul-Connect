package com.backhaulconnect.booking.infrastructure;
import com.backhaulconnect.booking.domain.validation.*;
import com.backhaulconnect.shared.domain.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@Component
public final class HmacQuoteSigner implements QuoteSigner {
    private final byte[] secret;private final ObjectMapper json;
    public HmacQuoteSigner(@Value("${BACKHAUL_QUOTE_SECRET:}") String encoded,ObjectMapper json){
        this.json=json;
        try{secret=Base64.getDecoder().decode(encoded);}catch(IllegalArgumentException invalid){throw new IllegalStateException("BACKHAUL_QUOTE_SECRET must be base64 encoding of at least 32 random bytes");}
        if(secret.length<32)throw new IllegalStateException("BACKHAUL_QUOTE_SECRET must contain at least 32 random bytes");
    }
    private byte[] mac(byte[] payload){try{var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret,"HmacSHA256"));return mac.doFinal(payload);}catch(java.security.GeneralSecurityException error){throw new IllegalStateException("HMAC unavailable",error);}}
    private Map<String,String> payload(QuoteClaims c){
        var map=new LinkedHashMap<String,String>();map.put("version","1");map.put("purpose","BOOKING_SUBMIT");map.put("actorId",Long.toString(c.actorId()));map.put("requestId",Long.toString(c.requestId()));map.put("tripId",Long.toString(c.tripId()));
        map.put("tripRevision",Long.toString(c.tripRevision()));map.put("requestRevision",Long.toString(c.requestRevision()));map.put("vehicleRevision",Long.toString(c.vehicleRevision()));map.put("amountThb",c.amountThb().toPlainString());map.put("detourKm",c.detourKm().toPlainString());map.put("issuedAt",c.issuedAt().toString());map.put("expiresAt",c.expiresAt().toString());map.put("nonce",c.nonce());return map;
    }
    private String encode(byte[] bytes){return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
    public String sign(QuoteClaims c){var bytes=json.writeValueAsBytes(payload(c));return encode(bytes)+"."+encode(mac(bytes));}
    public QuoteClaims verify(String token){
        try{
            if(token==null || token.length()>8192 || !token.matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"))throw invalid();
            var parts=token.split("\\.",-1);var bytes=Base64.getUrlDecoder().decode(parts[0]);var signature=Base64.getUrlDecoder().decode(parts[1]);
            if(!encode(bytes).equals(parts[0]) || !encode(signature).equals(parts[1]) || !MessageDigest.isEqual(mac(bytes),signature))throw invalid();
            var n=json.readTree(bytes);if(!n.isObject() || !n.path("version").asString().equals("1") || !n.path("purpose").asString().equals("BOOKING_SUBMIT"))throw invalid();
            java.util.function.Function<String,String> text=k->{var v=n.get(k);if(v==null || !v.isString())throw invalid();return v.asString();};
            var c=new QuoteClaims(Checks.identifier(text.apply("actorId"),"actorId",false),Checks.identifier(text.apply("requestId"),"requestId",false),Checks.identifier(text.apply("tripId"),"tripId",false),Checks.identifier(text.apply("tripRevision"),"tripRevision",true),Checks.identifier(text.apply("requestRevision"),"requestRevision",true),Checks.identifier(text.apply("vehicleRevision"),"vehicleRevision",true),Checks.decimal(text.apply("amountThb"),"amountThb",14,2,true),Checks.decimal(text.apply("detourKm"),"detourKm",12,3,true),Checks.timestamp(text.apply("issuedAt"),"issuedAt"),Checks.timestamp(text.apply("expiresAt"),"expiresAt"),text.apply("nonce"));
            if(!Arrays.equals(bytes,json.writeValueAsBytes(payload(c))))throw invalid();return c;
        }catch(RuntimeException error){throw invalid();}
    }
    private DomainFailure invalid(){return new DomainFailure("STALE_QUOTE","Invalid or expired quote");}
}
