package com.backhaulconnect.admin.application;

import com.backhaulconnect.account.application.AccountAccess;
import com.backhaulconnect.account.domain.*;
import com.backhaulconnect.admin.domain.*;
import com.backhaulconnect.booking.domain.BookingStatus;
import com.backhaulconnect.shared.application.*;
import com.backhaulconnect.shared.domain.*;
import com.backhaulconnect.shipment.domain.RequestStatus;
import com.backhaulconnect.trip.domain.TripStatus;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
public final class AdminService {
    private final AccountAccess access;private final AccountRepository accounts;private final AdminRepository repository;
    private final DomainWrites writes;private final StatusAudit audit;private final Clock clock;
    private final SuspensionPolicy policy=new SuspensionPolicy();
    public AdminService(AccountAccess access,AccountRepository accounts,AdminRepository repository,DomainWrites writes,StatusAudit audit,Clock clock) {
        this.access=access;this.accounts=accounts;this.repository=repository;this.writes=writes;this.audit=audit;this.clock=clock;
    }
    public PageSlice<AdminRepository.UserSummary> users(int page,int size,AccountStatus status) {
        access.require(Permission.ADMINISTER_ACCOUNTS);return repository.users(page,size,status);
    }
    public User changeStatus(long id,Long version,boolean suspend) {
        access.require(Permission.ADMINISTER_ACCOUNTS);
        return writes.execute(()->{
            var actor=access.require(Permission.ADMINISTER_ACCOUNTS);
            var target=accounts.findById(id).orElseThrow(()->new DomainFailure("NOT_FOUND","Resource not found"));
            if(version!=null)Checks.version(version,target.rowVersion());
            var next=suspend?AccountStatus.SUSPENDED:AccountStatus.ACTIVE;
            if(target.status()==next)throw new DomainFailure("INVALID_STATE","Account is already in requested state");
            if (suspend) {
                long activeAdministrators = target.role() == Role.ADMINISTRATOR
                        ? repository.activeAdministratorCount() : 0;
                policy.requireAdministratorSafety(actor, target, activeAdministrators);
                policy.requireNoOutstandingWork(repository.outstanding(id));
            }
            var before=target.status();if(suspend)target.suspend();else target.reactivate();
            var saved=accounts.save(target);
            audit.changed("USER",id,before.name(),next.name(),actor.id(),null,Checks.now(clock));
            return saved;
        });
    }
    public PageSlice<AdminRepository.TripSummary> trips(int page,int size,TripStatus status) {
        access.require(Permission.MONITOR_OPERATIONS);return repository.trips(page,size,status,Checks.now(clock));
    }
    public PageSlice<AdminRepository.RequestSummary> requests(int page,int size,RequestStatus status) {
        access.require(Permission.MONITOR_OPERATIONS);return repository.requests(page,size,status,Checks.now(clock));
    }
    public PageSlice<AdminRepository.BookingSummary> bookings(int page,int size,BookingStatus status) {
        access.require(Permission.MONITOR_OPERATIONS);return repository.bookings(page,size,status);
    }
}
