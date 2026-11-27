package com.backhaulconnect.shared.web;

import com.backhaulconnect.shared.domain.DomainFailure;
import java.util.Map;
import java.util.Set;

public final class Input {
    private final Map<String,Object> data;
    private final String prefix;
    public Input(Map<String,Object> data,String... allowed) {this(data,"",allowed);}
    private Input(Map<String,Object> data,String prefix,String[] allowed) {
        this.prefix=prefix;
        if(data==null) throw DomainFailure.invalid("$","JSON object required");
        Set<String> keys=Set.of(allowed);
        if(!keys.containsAll(data.keySet())) throw DomainFailure.invalid("$","Unknown write fields");
        this.data=data;
    }
    public java.util.List<String> strings(String key) {
        if(!(data.get(key) instanceof java.util.List<?> values)) throw DomainFailure.invalid(prefix+key,"Array of strings required");
        var result=new java.util.ArrayList<String>();
        for(Object value:values) {
            if(!(value instanceof String text)) throw DomainFailure.invalid(prefix+key,"Array of strings required");
            result.add(text);
        }
        return java.util.List.copyOf(result);
    }
    public boolean bool(String key) {
        if(!(data.get(key) instanceof Boolean value)) throw DomainFailure.invalid(prefix+key,"Boolean required");
        return value;
    }
    public boolean isNull(String key) {return data.get(key)==null;}
    public Input child(String key,String... allowed) {
        if(!(data.get(key) instanceof Map<?,?> values)) throw DomainFailure.invalid(prefix+key,"Object required");
        var copy=new java.util.LinkedHashMap<String,Object>();
        for(var entry:values.entrySet()) {
            if(!(entry.getKey() instanceof String name)) throw DomainFailure.invalid(prefix+key,"Invalid object fields");
            copy.put(name,entry.getValue());
        }
        return new Input(copy,prefix+key+".",allowed);
    }
    public String path(String key) {return prefix+key;}
    public boolean has(String key) { return data.containsKey(key); }
    public String text(String key) {
        if(!(data.get(key) instanceof String value)) throw DomainFailure.invalid(prefix+key,"String required");
        return value;
    }
    public String optionalText(String key) { return has(key)?text(key):null; }
    public void requireEdit(String... keys) {
        for(String key:keys) if(has(key)) return;
        throw DomainFailure.invalid("$","At least one editable field is required");
    }
}
