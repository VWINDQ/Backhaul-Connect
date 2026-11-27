package com.backhaulconnect.matching.infrastructure;

import com.backhaulconnect.account.domain.AccountRepository;
import com.backhaulconnect.account.domain.User;
import com.backhaulconnect.matching.domain.CandidateSet;
import com.backhaulconnect.matching.domain.MatchingCandidate;
import com.backhaulconnect.matching.domain.MatchingCandidateRepository;
import com.backhaulconnect.shipment.domain.ShipmentRequest;
import com.backhaulconnect.trip.domain.TripRepository;
import com.backhaulconnect.vehicle.domain.Vehicle;
import com.backhaulconnect.vehicle.domain.VehicleRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaMatchingCandidates implements MatchingCandidateRepository {
    private static final int BATCH_SIZE = 500;
    private final TripRepository trips;
    private final VehicleRepository vehicles;
    private final AccountRepository accounts;

    public JpaMatchingCandidates(TripRepository trips, VehicleRepository vehicles, AccountRepository accounts) {
        this.trips = trips;
        this.vehicles = vehicles;
        this.accounts = accounts;
    }

    private <T> List<T> batches(List<Long> ids, Function<List<Long>, List<T>> loader) {
        var result = new ArrayList<T>();
        for (int offset = 0; offset < ids.size(); offset += BATCH_SIZE) {
            result.addAll(loader.apply(ids.subList(offset, Math.min(offset + BATCH_SIZE, ids.size()))));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CandidateSet find(ShipmentRequest request, Instant now) {
        return load(request, null, now);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CandidateSet findOne(ShipmentRequest request, long tripId, Instant now) {
        return load(request, tripId, now);
    }

    private CandidateSet load(ShipmentRequest request, Long tripId, Instant now) {
        // A short consistent read snapshot ends here, before any engine routing calls.
        var cargo = request.plan().cargo();
        var available = tripId == null
                ? trips.findAvailableCandidates(cargo.capacity(), cargo.category(), now)
                : trips.findAvailableCandidate(tripId, cargo.capacity(), cargo.category(), now);
        if (available.trips().isEmpty()) return new CandidateSet(available.evaluatedCount(), List.of());
        List<Long> vehicleIds = available.trips().stream().map(trip -> trip.vehicleId()).distinct().toList();
        var byVehicle = new HashMap<Long, Vehicle>();
        batches(vehicleIds, vehicles::findByIds).forEach(vehicle -> byVehicle.put(vehicle.id(), vehicle));
        List<Long> carrierIds = byVehicle.values().stream().map(Vehicle::ownerId).distinct().toList();
        var byCarrier = new HashMap<Long, User>();
        batches(carrierIds, accounts::findByIds).forEach(carrier -> byCarrier.put(carrier.id(), carrier));
        var candidates = new ArrayList<MatchingCandidate>();
        for (var trip : available.trips()) {
            Vehicle vehicle = byVehicle.get(trip.vehicleId());
            if (vehicle == null || !byCarrier.containsKey(vehicle.ownerId())) {
                throw new IllegalStateException("Candidate snapshot references missing resources");
            }
            candidates.add(new MatchingCandidate(trip, vehicle, byCarrier.get(vehicle.ownerId())));
        }
        return new CandidateSet(available.evaluatedCount(), candidates);
    }
}
