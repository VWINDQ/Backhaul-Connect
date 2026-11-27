package com.backhaulconnect;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;
import com.backhaulconnect.shared.infrastructure.TransactionalDomainWrites;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Real MySQL defense/transaction tests; these do not claim booking service AC coverage. */
@Testcontainers
class PersistenceFoundationIT {
    @Container
    static final MySQLContainer MYSQL = new MySQLContainer(DockerImageName.parse(
            "mysql:8.4.13.1@sha256:8c233bad33d520a7aae1c1e619c3a9775f4a1ba2d463d692fada04ec7f40be00")
            .asCompatibleSubstituteFor("mysql"))
            .withDatabaseName("backhaul_test")
            .withUsername("backhaul_test")
            .withPassword(UUID.randomUUID().toString())
            .withCommand("--default-time-zone=+00:00");

    static String fixtureHash;

    static Flyway flyway() {
        return Flyway.configure().dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword())
                .locations("classpath:db/migration").load();
    }

    static Connection connection() throws SQLException {
        var connection = DriverManager.getConnection(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());
        connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
        return connection;
    }

    @BeforeAll
    static void cleanInstallAndUpgrade() throws Exception {
        var v1 = Flyway.configure().dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword())
                .locations("classpath:db/migration").target("1").load();
        assertEquals(1, v1.migrate().migrationsExecuted);
        try (var c = connection()) {
            assertEquals(1, scalar(c, "SELECT COUNT(*) FROM business_write_guard WHERE id=1"));
        }
        var v3 = Flyway.configure().dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword())
                .locations("classpath:db/migration").target("3").load();
        assertEquals(2, v3.migrate().migrationsExecuted);
        try(var c=connection();var s=c.createStatement()) {
            s.executeUpdate("INSERT INTO users(id,name,email,phone,password_hash,role,status) VALUES(99,'Synthetic upgrade preservation','upgrade@example.invalid','+66812345678','explicit synthetic noncredential','SHIPPER','ACTIVE')");
        }
        assertEquals(1, flyway().migrate().migrationsExecuted);
        try(var c=connection()) { assertEquals(1,scalar(c,"SELECT COUNT(*) FROM users WHERE id=99 AND email='upgrade@example.invalid'")); }

        flyway().validate();
        assertEquals(0, flyway().migrate().migrationsExecuted);
        fixtureHash = new BCryptPasswordEncoder().encode(UUID.randomUUID().toString());
    }

    @BeforeEach
    void resetExplicitFixtures() throws Exception {
        try (var c = connection(); var statement = c.createStatement()) {
            for (var table : new String[]{"impact_baselines", "booking_status_events", "bookings", "shipment_requests",
                    "backhaul_trips", "vehicle_cargo_categories", "vehicles", "users"}) {
                statement.executeUpdate("DELETE FROM " + table);
            }
            for (long id = 1; id <= 3; id++) {
                try (var insert = c.prepareStatement("INSERT INTO users(id,name,email,phone,password_hash,role,status) VALUES(?,?,?,?,?,?,?)")) {
                    insert.setLong(1, id); insert.setString(2, "Explicit synthetic fixture " + id);
                    insert.setString(3, "fixture" + id + "@example.invalid"); insert.setString(4, "+66812345678");
                    insert.setString(5, fixtureHash); insert.setString(6, id == 1 ? "CARRIER" : "SHIPPER");
                    insert.setString(7, "ACTIVE"); insert.executeUpdate();
                }
            }
            statement.executeUpdate("INSERT INTO vehicles(id,owner_id,license_plate,vehicle_type,max_weight_kg,max_volume_m3) VALUES(1,1,'DEMO-1','TRUCK',1000.000,5.000)");
            statement.executeUpdate("INSERT INTO vehicle_cargo_categories VALUES(1,'GENERAL')");
            statement.executeUpdate("""
                    INSERT INTO backhaul_trips(id,vehicle_id,origin_label,destination_label,origin_lat,origin_lon,destination_lat,destination_lon,
                    departure_at,latest_arrival_at,advertised_weight_kg,advertised_volume_m3,remaining_weight_kg,remaining_volume_m3,
                    vehicle_max_weight_snapshot,vehicle_max_volume_snapshot,max_detour_km,base_price_thb,detour_rate_thb_per_km,status)
                    VALUES(1,1,'Synthetic origin','Synthetic destination',18.700000,99.000000,13.700000,100.500000,
                    '2040-01-01 01:00:00','2040-01-01 15:00:00',600.000,2.400,600.000,2.400,1000.000,5.000,50.000,1700.00,20.00,'OPEN')
                    """);
            for (int id = 1; id <= 2; id++) {
                statement.executeUpdate("""
                        INSERT INTO shipment_requests(id,shipper_id,cargo_name,cargo_category,cargo_weight_kg,cargo_volume_m3,pickup_label,dropoff_label,
                        pickup_lat,pickup_lon,dropoff_lat,dropoff_lon,earliest_pickup_at,latest_pickup_at,delivery_deadline_at,budget_thb,max_detour_km,status)
                        VALUES(%d,%d,'Synthetic cargo','GENERAL',300.000,1.200,'Synthetic pickup','Synthetic dropoff',18.500000,99.100000,
                        13.800000,100.600000,'2040-01-01 01:00:00','2040-01-01 04:00:00','2040-01-01 14:00:00',2500.00,50.000,'OPEN')
                        """.formatted(id, id + 1));
            }
        }
    }

    static long scalar(Connection c, String sql) throws SQLException {
        try (var statement = c.createStatement(); var result = statement.executeQuery(sql)) {
            assertTrue(result.next()); return result.getLong(1);
        }
    }

    static void booking(Connection c, long id, long request, String status) throws SQLException {
        // Schema-only fixture JSON; not route evidence for an application booking command.
        try (PreparedStatement s = c.prepareStatement("""
                INSERT INTO bookings(id,trip_id,request_id,status,quoted_amount_thb,quoted_at,base_price_snapshot_thb,
                detour_rate_snapshot_thb_per_km,trip_content_revision,request_content_revision,vehicle_content_revision,
                cargo_weight_snapshot_kg,cargo_volume_snapshot_m3,original_distance_km,new_distance_km,detour_km,route_metrics_json)
                VALUES(?,1,?,?,1800.00,'2040-01-01 00:00:00.123456',1700.00,20.00,0,0,0,300.000,1.200,700.000,705.000,5.000,'{"schemaVersion":"1.0.0","fixture":true}')
                """)) {
            s.setLong(1, id); s.setLong(2, request); s.setString(3, status); s.executeUpdate();
        }
    }

    @Test void DD03_guardExistsAndFlywayIsRepeatable() throws Exception {
        assertEquals(4, flyway().info().applied().length);
        flyway().validate(); assertEquals(0, flyway().migrate().migrationsExecuted);
        try (var c = connection()) {
            assertEquals(1, scalar(c, "SELECT COUNT(*) FROM business_write_guard"));
            assertEquals(9, scalar(c, "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name<>'flyway_schema_history'"));
        }
    }

    @Test void BR50_51_impactBaselineConstraintsRequireProvenanceAndPreserveHistory() throws Exception {
        try(var c=connection();var statement=c.createStatement()) {
            booking(c,1,1,"PENDING");booking(c,2,2,"PENDING");
            statement.executeUpdate("INSERT INTO impact_baselines(booking_id,reference_cost_thb,cost_source,assumptions,source_kind,created_at) VALUES(1,3500,'Synthetic test cost','Correctness fixture only','SYNTHETIC','2040-01-01 00:00:00')");
            for(String values:java.util.List.of(
                    "2,-1,'synthetic',NULL,NULL,'fixture','SYNTHETIC'",
                    "2,3500,NULL,NULL,NULL,'fixture','SYNTHETIC'",
                    "2,NULL,NULL,0,'synthetic factor','fixture','SYNTHETIC'",
                    "2,NULL,NULL,1,NULL,'fixture','SYNTHETIC'",
                    "2,NULL,NULL,NULL,NULL,'','SYNTHETIC'",
                    "2,NULL,NULL,NULL,NULL,'fixture','synthetic'")) {
                assertEquals(3819,assertThrows(SQLException.class,()->statement.executeUpdate("INSERT INTO impact_baselines(booking_id,reference_cost_thb,cost_source,original_factor,emission_source,assumptions,source_kind,created_at) VALUES("+values+",'2040-01-01 00:00:00')")).getErrorCode());
            }
            assertEquals(1062,assertThrows(SQLException.class,()->statement.executeUpdate("INSERT INTO impact_baselines(booking_id,assumptions,source_kind,created_at) VALUES(1,'fixture','SYNTHETIC','2040-01-01 00:00:00')")).getErrorCode());
            assertEquals(1452,assertThrows(SQLException.class,()->statement.executeUpdate("INSERT INTO impact_baselines(booking_id,assumptions,source_kind,created_at) VALUES(999,'fixture','SYNTHETIC','2040-01-01 00:00:00')")).getErrorCode());
            assertEquals(1451,assertThrows(SQLException.class,()->statement.executeUpdate("DELETE FROM bookings WHERE id=1")).getErrorCode());
        }
    }

    @Test void DT15_multiplePendingDoNotOccupyActiveTripKey() throws Exception {
        try (var c = connection()) {
            booking(c, 1, 1, "PENDING"); booking(c, 2, 2, "PENDING");
            assertEquals(0, scalar(c, "SELECT COUNT(active_trip_key) FROM bookings"));
            assertEquals(2, scalar(c, "SELECT COUNT(active_request_key) FROM bookings"));
            assertEquals(600, scalar(c, "SELECT remaining_weight_kg FROM backhaul_trips WHERE id=1"));
        }
    }

    @Test void DT15_activeRequestUniqueAndTerminalRelease() throws Exception {
        try (var c = connection(); var s = c.createStatement()) {
            booking(c, 1, 1, "PENDING");
            assertEquals(1062, assertThrows(SQLException.class, () -> booking(c, 2, 1, "PENDING")).getErrorCode());
            s.executeUpdate("UPDATE bookings SET status='REJECTED' WHERE id=1");
            booking(c, 3, 1, "PENDING");
            assertEquals(2, scalar(c, "SELECT COUNT(*) FROM bookings"));
        }
    }

    @Test void DT15_onlyOneConfirmedActiveBookingEvenWithRemainingCapacity() throws Exception {
        try (var c = connection(); var s = c.createStatement()) {
            booking(c, 1, 1, "PENDING"); booking(c, 2, 2, "PENDING");
            s.executeUpdate("UPDATE bookings SET status='ACCEPTED' WHERE id=1");
            assertEquals(1062, assertThrows(SQLException.class, () ->
                    s.executeUpdate("UPDATE bookings SET status='ACCEPTED' WHERE id=2")).getErrorCode());
            assertEquals(1, scalar(c, "SELECT COUNT(active_trip_key) FROM bookings"));
        }
    }

    @Test void DBChecks_negativeCapacityAndInvalidEnumsRejected() throws Exception {
        try (var c = connection(); var s = c.createStatement()) {
            assertThrows(SQLException.class, () -> s.executeUpdate("UPDATE vehicles SET max_weight_kg=-1 WHERE id=1"));
            assertThrows(SQLException.class, () -> s.executeUpdate("UPDATE shipment_requests SET cargo_category='COLD_CHAIN' WHERE id=1"));
            assertThrows(SQLException.class, () -> s.executeUpdate("UPDATE backhaul_trips SET status='open' WHERE id=1"));
            assertThrows(SQLException.class, () -> s.executeUpdate("INSERT INTO business_write_guard VALUES(2)"));
        }
    }

    @Test void DBChecks_foreignKeysRestrictHistoryDeletion() throws Exception {
        try (var c = connection(); var s = c.createStatement()) {
            booking(c, 1, 1, "PENDING");
            assertEquals(1451, assertThrows(SQLException.class, () -> s.executeUpdate("DELETE FROM backhaul_trips WHERE id=1")).getErrorCode());
            assertEquals(1452, assertThrows(SQLException.class, () -> s.executeUpdate("UPDATE vehicles SET owner_id=999 WHERE id=1")).getErrorCode());
        }
    }

    @Test void DBChecks_detourPriceAndAuditIdentityCannotContradict() throws Exception {
        try (var c = connection(); var s = c.createStatement()) {
            booking(c, 1, 1, "PENDING");
            assertThrows(SQLException.class, () -> s.executeUpdate("UPDATE bookings SET detour_km=7 WHERE id=1"));
            assertThrows(SQLException.class, () -> s.executeUpdate("UPDATE bookings SET quoted_amount_thb=1 WHERE id=1"));
            assertThrows(SQLException.class, () -> s.executeUpdate("INSERT INTO booking_status_events(booking_id,next_status,actor_kind,occurred_at) VALUES(1,'PENDING','USER',UTC_TIMESTAMP(6))"));
            assertThrows(SQLException.class, () -> s.executeUpdate("INSERT INTO booking_status_events(booking_id,next_status,actor_kind,occurred_at) VALUES(1,'ACCEPTED','SYSTEM',UTC_TIMESTAMP(6))"));
            s.executeUpdate("INSERT INTO booking_status_events(booking_id,next_status,actor_kind,occurred_at) VALUES(1,'PENDING','SYSTEM',UTC_TIMESTAMP(6))");
        }
    }

    @Test void NFR13_rollbackRestoresAllAffectedRows() throws Exception {
        try (var c = connection()) {
            c.setAutoCommit(false);
            booking(c, 1, 1, "PENDING");
            try (var s = c.createStatement()) {
                s.executeUpdate("UPDATE backhaul_trips SET remaining_weight_kg=300 WHERE id=1");
            }
            c.rollback();
        }
        try (var c = connection()) {
            assertEquals(0, scalar(c, "SELECT COUNT(*) FROM bookings"));
            assertEquals(600, scalar(c, "SELECT remaining_weight_kg FROM backhaul_trips WHERE id=1"));
        }
    }

    @Test void DD03_guardSerializesIndependentConnections() throws Exception {
        try (var first = connection(); var second = connection()) {
            first.setAutoCommit(false); second.setAutoCommit(false);
            try (var lock = first.createStatement(); var contender = second.createStatement()) {
                lock.executeQuery("SELECT id FROM business_write_guard WHERE id=1 FOR UPDATE").close();
                contender.execute("SET SESSION innodb_lock_wait_timeout=1");
                assertEquals(1205, assertThrows(SQLException.class, () ->
                        contender.executeQuery("SELECT id FROM business_write_guard WHERE id=1 FOR UPDATE")).getErrorCode());
                first.rollback(); second.rollback();
                contender.executeQuery("SELECT id FROM business_write_guard WHERE id=1 FOR UPDATE").close();
                second.rollback();
            }
        }
    }

    @Test void TC02_TC10_microsecondsAndDecimalScalesRoundTrip() throws Exception {
        try (var c = connection()) {
            booking(c, 1, 1, "PENDING");
            try (var s = c.createStatement(); var r = s.executeQuery("SELECT quoted_at,quoted_amount_thb,detour_km FROM bookings WHERE id=1")) {
                assertTrue(r.next());
                assertEquals(123456000, r.getTimestamp(1).toLocalDateTime().getNano());
                assertEquals("1800.00", r.getBigDecimal(2).toPlainString());
                assertEquals("5.000", r.getBigDecimal(3).toPlainString());
            }
        }
    }

    @Test void DD03_transactionAdapterUsesReadCommittedAndRollsBackCallbackFailure() throws Exception {
        var dataSource = new DriverManagerDataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());
        var jdbc = new JdbcTemplate(dataSource);
        var writes = new TransactionalDomainWrites(new DataSourceTransactionManager(dataSource), jdbc);
        assertEquals("READ-COMMITTED", writes.execute(() -> jdbc.queryForObject("SELECT @@transaction_isolation", String.class)));
        assertThrows(IllegalStateException.class, () -> writes.execute(() -> {
            jdbc.update("UPDATE backhaul_trips SET remaining_weight_kg=300 WHERE id=1");
            throw new IllegalStateException("Injected transactional failure");
        }));
        assertEquals(600, jdbc.queryForObject("SELECT remaining_weight_kg FROM backhaul_trips WHERE id=1", Integer.class));
    }
}
