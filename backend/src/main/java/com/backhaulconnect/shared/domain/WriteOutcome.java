package com.backhaulconnect.shared.domain;
/** A deliberate domain conflict returned only after DomainWrites has committed its value. */
public record WriteOutcome<T>(T value,DomainFailure failure) {
    public static <T> WriteOutcome<T> success(T value){return new WriteOutcome<>(value,null);}
    public static <T> WriteOutcome<T> conflict(String code,String message){return new WriteOutcome<>(null,new DomainFailure(code,message));}
    public T orThrow(){if(failure!=null)throw failure;return value;}
}
