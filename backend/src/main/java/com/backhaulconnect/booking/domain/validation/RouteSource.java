package com.backhaulconnect.booking.domain.validation;
import com.backhaulconnect.shared.domain.*;
public record RouteSource(Kind kind,String provider,String profile,String datasetVersion,String fixtureId) {
    public enum Kind {LIVE,FIXTURE}
    public RouteSource {
        if(kind==null)throw DomainFailure.invalid("source","Source required");
        provider=Checks.text(provider,"source.provider",120);profile=Checks.text(profile,"source.profile",120);
        if(datasetVersion!=null)datasetVersion=Checks.text(datasetVersion,"source.datasetVersion",120);
        if(kind==Kind.FIXTURE)fixtureId=Checks.text(fixtureId,"source.fixtureId",120);
        else if(fixtureId!=null)throw DomainFailure.invalid("source.fixtureId","LIVE source cannot have fixture ID");
    }
}
