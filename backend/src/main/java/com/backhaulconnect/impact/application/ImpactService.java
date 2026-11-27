package com.backhaulconnect.impact.application;

import com.backhaulconnect.account.application.AccountAccess;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.impact.domain.*;
import com.backhaulconnect.shared.domain.*;
import java.time.*;
import org.springframework.stereotype.Service;

@Service
public final class ImpactService {
    public record Result(Instant from, Instant to, Instant asOf, ImpactRepository.Scope scope,
                         ImpactRepository.Snapshot snapshot, ImpactCalculator.Summary summary) {}
    private final AccountAccess access;private final ImpactRepository repository;private final Clock clock;
    private final ImpactCalculator calculator = new ImpactCalculator();
    public ImpactService(AccountAccess access, ImpactRepository repository, Clock clock) {
        this.access=access;this.repository=repository;this.clock=clock;
    }
    public Result summary(Instant from, Instant to, boolean system) {
        var actor=access.require(system ? Permission.VIEW_SYSTEM_IMPACT : Permission.VIEW_OWN_IMPACT);
        var now=Checks.now(clock);
        if(from==null || to==null || !from.isBefore(to) || to.isAfter(now))
            throw DomainFailure.invalid("from/to","Require from < to <= current snapshot time");
        var scope=system ? ImpactRepository.Scope.SYSTEM : actor.role()==Role.CARRIER ? ImpactRepository.Scope.CARRIER : ImpactRepository.Scope.SHIPPER;
        var snapshot=repository.snapshot(scope,actor.id(),from,to,now);
        return new Result(from,to,now,scope,snapshot,calculator.summarize(snapshot));
    }
}
