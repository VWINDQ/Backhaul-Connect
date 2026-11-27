package com.backhaulconnect.shared.domain;
import java.time.Instant;
public record TimeRange(Instant start,Instant end) {
    public TimeRange {if(start==null || end==null || !end.isAfter(start)) throw DomainFailure.invalid("latestArrivalAt","Arrival must follow departure");}
    public boolean overlaps(TimeRange other) {return start.isBefore(other.end) && other.start.isBefore(end);}
}
