package com.backhaulconnect;

import com.backhaulconnect.demo.SyntheticDemoSeed;
import com.backhaulconnect.demo.application.DemoSeedConfig;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class SyntheticDemoSeedIT {
    @Container static final MySQLContainer MYSQL=new MySQLContainer(DockerImageName.parse(
            "mysql:8.4.13.1@sha256:8c233bad33d520a7aae1c1e619c3a9775f4a1ba2d463d692fada04ec7f40be00").asCompatibleSubstituteFor("mysql"))
            .withDatabaseName("backhaul_demo_review").withUsername("demo_test").withPassword(UUID.randomUUID().toString())
            .withCommand("--default-time-zone=+00:00");

    @Test void freshRealMySqlSeedUsesActualFixtureServicesAndRefusesEveryRerunWithoutDataChanges() throws Exception {
        var variables=DemoSeedConfigTest.variables(MYSQL.getJdbcUrl(),MYSQL.getUsername(),MYSQL.getPassword());
        var config=DemoSeedConfig.from(variables);
        var manifest=SyntheticDemoSeed.run(variables);
        assertEquals(List.of("B","A","D"),manifest.get("initialBalancedOrder"));
        assertEquals(List.of("61.20","60.30","29.33"),manifest.get("initialBalancedScores"));
        assertTrue(Instant.parse((String)manifest.get("departureAt")).isAfter(Instant.now().plusSeconds(6*86400)));
        var jdbc=new JdbcTemplate(new DriverManagerDataSource(config.databaseUrl(),config.databaseUser(),config.databasePassword()));
        for(var entry:Map.of("users",3,"vehicles",7,"backhaul_trips",7,"shipment_requests",4,"bookings",3,"impact_baselines",1).entrySet())
            assertEquals(entry.getValue(),jdbc.queryForObject("SELECT COUNT(*) FROM "+entry.getKey(),Integer.class));
        assertEquals(List.of("ACCEPTED","DELIVERED","PENDING"),jdbc.queryForList("SELECT status FROM bookings ORDER BY status",String.class));
        assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE role='ADMINISTRATOR' AND status='ACTIVE'",Integer.class));
        assertEquals(3,jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE JSON_UNQUOTE(JSON_EXTRACT(route_metrics_json,'$.source.kind'))='FIXTURE'",Integer.class));
        assertEquals("SYNTHETIC",jdbc.queryForObject("SELECT source_kind FROM impact_baselines",String.class));
        String stored=jdbc.queryForObject("SELECT password_hash FROM users WHERE role='SHIPPER'",String.class);
        assertNotEquals(config.shipper().password(),stored);assertTrue(new BCryptPasswordEncoder().matches(config.shipper().password(),stored));
        var json=new ObjectMapper();var impact=json.valueToTree(manifest.get("impactExample"));
        assertEquals(1,impact.get("completedShipments").asInt());assertEquals("1700.00",impact.get("estimatedCostSavingsThb").asString());
        assertEquals("-304.000000",impact.get("estimatedCo2AvoidedKg").asString());assertTrue(impact.get("matchingSuccessRate").isNull());
        var before=jdbc.queryForList("SELECT id,status,row_version,password_hash FROM users ORDER BY id");
        assertThrows(IllegalStateException.class,()->SyntheticDemoSeed.run(variables));
        assertEquals(before,jdbc.queryForList("SELECT id,status,row_version,password_hash FROM users ORDER BY id"));
        assertEquals(3,jdbc.queryForObject("SELECT COUNT(*) FROM bookings",Integer.class));
        String serialized=json.writeValueAsString(manifest);
        for(var secret:List.of(config.databasePassword(),config.quoteSecret(),config.carrier().password(),config.shipper().password(),config.administrator().password()))
            assertFalse(serialized.contains(secret));
        var output=Path.of("target/demo-seed-verification.json");
        Files.writeString(output,json.writerWithDefaultPrettyPrinter().writeValueAsString(manifest));
    }
}
