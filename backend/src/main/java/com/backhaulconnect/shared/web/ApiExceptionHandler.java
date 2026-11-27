package com.backhaulconnect.shared.web;

import com.backhaulconnect.shared.domain.DomainFailure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public final class ApiExceptionHandler {
    private static final Logger LOG=LoggerFactory.getLogger(ApiExceptionHandler.class);
    private final ApiErrors errors;
    public ApiExceptionHandler(ApiErrors errors) {this.errors=errors;}
    private ResponseEntity<ApiErrors.ErrorBody> response(String code,String message,String field) {
        var body=errors.body(code,message,field);
        return ResponseEntity.status(errors.status(code)).header("X-Trace-Id",body.traceId()).header("Cache-Control","no-store").body(body);
    }
    @ExceptionHandler(DomainFailure.class)
    ResponseEntity<ApiErrors.ErrorBody> domain(DomainFailure failure) { return response(failure.code(),failure.getMessage(),failure.field()); }
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ApiErrors.ErrorBody> authentication() { return response("UNAUTHENTICATED","Invalid credentials or authentication required",null); }
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiErrors.ErrorBody> forbidden() { return response("FORBIDDEN","Operation not allowed",null); }
    @ExceptionHandler({HttpMessageNotReadableException.class,MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiErrors.ErrorBody> malformed() { return response("VALIDATION_ERROR","Invalid request format",null); }
    @ExceptionHandler(org.springframework.web.bind.MissingServletRequestParameterException.class)
    ResponseEntity<ApiErrors.ErrorBody> missingParameter() {return response("VALIDATION_ERROR","Required parameter missing",null);}
    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiErrors.ErrorBody> unsupportedMethod(org.springframework.web.HttpRequestMethodNotSupportedException failure) {
        var response=response("METHOD_NOT_ALLOWED","HTTP method not supported",null);
        var headers=new org.springframework.http.HttpHeaders();headers.putAll(response.getHeaders());
        if(failure.getSupportedHttpMethods()!=null)headers.setAllow(failure.getSupportedHttpMethods());
        return new ResponseEntity<>(response.getBody(),headers,response.getStatusCode());
    }
    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ApiErrors.ErrorBody> unsupportedMedia() {return response("UNSUPPORTED_MEDIA_TYPE","Content type not supported",null);}
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiErrors.ErrorBody> missing() { return response("NOT_FOUND","Resource not found",null); }
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ResponseEntity<ApiErrors.ErrorBody> optimistic() { return response("VERSION_CONFLICT","Resource changed; refresh before editing",null); }
    @ExceptionHandler({DataIntegrityViolationException.class,PessimisticLockingFailureException.class})
    ResponseEntity<ApiErrors.ErrorBody> conflict() { return response("INVALID_STATE","Operation conflicted; refresh and retry",null); }
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiErrors.ErrorBody> unexpected(Exception failure) {
        var body=errors.body("INTERNAL_ERROR","Operation failed",null);
        LOG.error("Operation failed; type={} traceId={}",failure.getClass().getSimpleName(),body.traceId());
        return ResponseEntity.status(500).header("X-Trace-Id",body.traceId()).header("Cache-Control","no-store").body(body);
    }
}
