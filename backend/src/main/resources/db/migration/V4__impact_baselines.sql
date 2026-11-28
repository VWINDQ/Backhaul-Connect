CREATE TABLE impact_baselines (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    reference_cost_thb DECIMAL(14,2) NULL,
    avoided_separate_distance_km DECIMAL(12,3) NULL,
    original_factor DECIMAL(12,6) NULL,
    separate_factor DECIMAL(12,6) NULL,
    loaded_factor DECIMAL(12,6) NULL,
    cost_source VARCHAR(500) NULL,
    emission_source VARCHAR(500) NULL,
    assumptions TEXT NOT NULL,
    source_kind VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_impact_booking UNIQUE (booking_id),
    CONSTRAINT fk_impact_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE RESTRICT,
    CONSTRAINT ck_impact_cost CHECK (reference_cost_thb IS NULL OR reference_cost_thb >= 0),
    CONSTRAINT ck_impact_distance CHECK (avoided_separate_distance_km IS NULL OR avoided_separate_distance_km >= 0),
    CONSTRAINT ck_impact_factors CHECK ((original_factor IS NULL OR original_factor > 0)
        AND (separate_factor IS NULL OR separate_factor > 0) AND (loaded_factor IS NULL OR loaded_factor > 0)),
    CONSTRAINT ck_impact_cost_source CHECK (reference_cost_thb IS NULL OR (cost_source IS NOT NULL AND CHAR_LENGTH(TRIM(cost_source)) > 0)),
    CONSTRAINT ck_impact_emission_source CHECK ((avoided_separate_distance_km IS NULL AND original_factor IS NULL
        AND separate_factor IS NULL AND loaded_factor IS NULL) OR (emission_source IS NOT NULL AND CHAR_LENGTH(TRIM(emission_source)) > 0)),
    CONSTRAINT ck_impact_assumptions CHECK (CHAR_LENGTH(TRIM(assumptions)) > 0),
    CONSTRAINT ck_impact_kind CHECK (source_kind IN ('SYNTHETIC','REFERENCED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
