package com.backhaulconnect.shared.domain;
import java.util.List;
public record PageSlice<T>(List<T> items,int page,int size,long total) {
    public PageSlice {items=List.copyOf(items);}
    public <R> PageSlice<R> map(java.util.function.Function<T,R> mapper) {return new PageSlice<>(items.stream().map(mapper).toList(),page,size,total);}
}
