package com.backhaulconnect.booking.domain;
public record ActorRef(Kind kind,Long userId) {
    public enum Kind {USER,SYSTEM}
    public ActorRef {if(kind==null || (kind==Kind.USER && (userId==null || userId<=0)) || (kind==Kind.SYSTEM && userId!=null))throw new IllegalArgumentException("Invalid audit actor");}
    public static ActorRef user(long id){return new ActorRef(Kind.USER,id);}
    public static ActorRef system(){return new ActorRef(Kind.SYSTEM,null);}
}
