package com.backhaulconnect.shared.domain;

public final class DomainFailure extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String code;
    private final String field;
    public DomainFailure(String code, String message) { this(code, null, message); }
    public DomainFailure(String code, String field, String message) {
        super(message); this.code = code; this.field = field;
    }
    public String code() { return code; }
    public String field() { return field; }
    public static DomainFailure invalid(String field, String message) {
        return new DomainFailure("VALIDATION_ERROR", field, message);
    }
}
