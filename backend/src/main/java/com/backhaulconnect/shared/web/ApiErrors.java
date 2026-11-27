package com.backhaulconnect.shared.web;

import com.backhaulconnect.shared.domain.DomainFailure;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
public final class ApiErrors {
    public record FieldError(String field,String message) {}
    public record ErrorBody(String code,String message,List<FieldError> fieldErrors,String traceId) {}
    private final ObjectMapper json;
    public ApiErrors(ObjectMapper json) { this.json=json; }
    public ErrorBody body(String code,String message,String field) {
        String trace=MDC.get("traceId"); if(trace==null) trace=UUID.randomUUID().toString();
        return new ErrorBody(code,message,field==null?List.of():List.of(new FieldError(field,message)),trace);
    }
    public int status(String code) {
        return switch(code) {
            case "VALIDATION_ERROR" -> 400;
            case "UNAUTHENTICATED" -> 401;
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            case "METHOD_NOT_ALLOWED" -> 405;
            case "UNSUPPORTED_MEDIA_TYPE" -> 415;
            case "RATE_LIMITED" -> 429;
            case "ROUTING_UNAVAILABLE" -> 503;
            case "INTERNAL_ERROR" -> 500;
            default -> 409;
        };
    }
    public void send(HttpServletResponse response,String code,String message) throws IOException {
        var error=body(code,message,null);
        response.setStatus(status(code)); response.setContentType("application/json"); response.setCharacterEncoding("UTF-8");
        response.setHeader("X-Trace-Id",error.traceId()); response.setHeader("Cache-Control","no-store");
        json.writeValue(response.getOutputStream(),error);
    }
}
