package com.backhaulconnect.trip.infrastructure.persistence;

/** One DD-08 predicate reused by booking/write checks and matching's set-based query. */
final class TripScheduleSql {
    private TripScheduleSql() {}

    static final String BLOCKS_OTHER = """
        busy.vehicle_id = candidate.vehicle_id
        AND (candidate.id IS NULL OR busy.id <> candidate.id)
        AND (
            (busy.status IN ('OPEN','RESERVED','IN_PROGRESS','COMPLETED')
             AND busy.departure_at < candidate.latest_arrival_at
             AND busy.latest_arrival_at > candidate.departure_at
             AND (busy.status <> 'OPEN' OR busy.departure_at > :now))
            OR (busy.status IN ('RESERVED','IN_PROGRESS') AND busy.latest_arrival_at <= :now)
        )
        """;
}
