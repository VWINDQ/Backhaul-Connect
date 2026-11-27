-- Preserve applied V1/V2 checksums. Legacy rows have no trustworthy reconstructable snapshot.
ALTER TABLE bookings ADD COLUMN booking_input_snapshot_json JSON NULL,
    ADD CONSTRAINT ck_booking_input_snapshot CHECK (booking_input_snapshot_json IS NULL OR JSON_TYPE(booking_input_snapshot_json) = 'OBJECT');
