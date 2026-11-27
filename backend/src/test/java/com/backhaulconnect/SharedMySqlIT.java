package com.backhaulconnect;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;
import java.time.*;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"backhaul.rate-limit.auth-per-minute=10000","backhaul.expiry.enabled=false"})
@Import(SharedMySqlIT.TestClockConfiguration.class)
abstract class SharedMySqlIT {
    static final byte[] TEST_QUOTE_KEY=new java.security.SecureRandom().generateSeed(32);
    static final MySQLContainer MYSQL=new MySQLContainer(DockerImageName.parse("mysql:8.4.13.1@sha256:8c233bad33d520a7aae1c1e619c3a9775f4a1ba2d463d692fada04ec7f40be00").asCompatibleSubstituteFor("mysql"))
            .withDatabaseName("backhaul_api_test").withUsername("backhaul_test").withPassword(UUID.randomUUID().toString())
            .withCommand("--default-time-zone=+00:00");
    static {MYSQL.start();}
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",MYSQL::getJdbcUrl);registry.add("spring.datasource.username",MYSQL::getUsername);
        registry.add("spring.datasource.password",MYSQL::getPassword);
        registry.add("BACKHAUL_QUOTE_SECRET",()->java.util.Base64.getEncoder().encodeToString(TEST_QUOTE_KEY));
    }
    static final class TestClock extends Clock {
        private final AtomicReference<Instant> value=new AtomicReference<>(Instant.parse("2026-12-01T00:00:00Z"));
        void set(Instant instant) {value.set(instant);}
        public ZoneId getZone() {return ZoneOffset.UTC;}
        public Clock withZone(ZoneId zone) {return Clock.fixed(instant(),zone);}
        public Instant instant() {return value.get();}
    }
    @TestConfiguration static class TestClockConfiguration {
        @Bean @Primary FaultingBookingRepository faultingBookings(@org.springframework.beans.factory.annotation.Qualifier("jpaBookingRepository") com.backhaulconnect.booking.domain.BookingRepository delegate){return new FaultingBookingRepository(delegate);}
        @Bean @Primary RoutingDouble routingDouble(TestClock clock) {return new RoutingDouble(clock);}
        @Bean @Primary TestClock testClock() {return new TestClock();}
    }
}
