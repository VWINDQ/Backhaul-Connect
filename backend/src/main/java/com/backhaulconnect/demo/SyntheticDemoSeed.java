package com.backhaulconnect.demo;

import com.backhaulconnect.BackhaulConnectApplication;
import com.backhaulconnect.demo.application.*;
import com.backhaulconnect.demo.infrastructure.SyntheticDemoSeeder;
import java.sql.*;
import java.util.*;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.*;
import tools.jackson.databind.ObjectMapper;

/** Explicit operator entry point only; ordinary backend startup never executes the seed. */
public final class SyntheticDemoSeed {
    private SyntheticDemoSeed() {}

    public static void requireEmptySchema(DemoSeedConfig config) throws SQLException {
        try (var connection = DriverManager.getConnection(config.databaseUrl(),config.databaseUser(),config.databasePassword());
             var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE()")) {
            if (!rows.next() || rows.getLong(1) != 0)
                throw new IllegalStateException("Seed requires a fresh empty schema; existing data/schema will not be overwritten");
        }
    }

    public static Map<String,Object> run(Map<String,String> variables) throws SQLException {
        var config = DemoSeedConfig.from(variables); // Reject nonlocal/production/missing credentials before connecting.
        requireEmptySchema(config); // Before Flyway or any application runner can change an existing schema.
        var properties = new HashMap<String,Object>();
        properties.put("spring.datasource.url",config.databaseUrl());properties.put("spring.datasource.username",config.databaseUser());
        properties.put("spring.datasource.password",config.databasePassword());properties.put("BACKHAUL_QUOTE_SECRET",config.quoteSecret());
        properties.put("spring.profiles.active","synthetic-demo-seed");properties.put("server.port","0");properties.put("server.address","127.0.0.1");
        properties.put("backhaul.routing.mode","FIXTURE");properties.put("backhaul.routing.fixture-resource","routing/phase5-demo.json");
        properties.put("backhaul.expiry.enabled","false");
        for (String key : List.of("BACKHAUL_ADMIN_EMAIL","BACKHAUL_ADMIN_PASSWORD","BACKHAUL_ADMIN_PHONE")) properties.put(key,"");
        var environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().addFirst(new MapPropertySource("explicit-synthetic-demo",properties));
        var app = new SpringApplication(BackhaulConnectApplication.class);
        app.setEnvironment(environment);
        app.setRegisterShutdownHook(false);
        try (var context = app.run()) {
            return new SyntheticDemoSeeder(context).seed(config);
        }
    }

    public static void main(String[] args) {
        try {
            var result = run(System.getenv());
            System.out.println("SYNTHETIC_DEMO_MANIFEST=" + new ObjectMapper().writeValueAsString(result));
        } catch (Exception failure) {
            System.err.println("Synthetic demo seed refused/failed (" + failure.getClass().getSimpleName()
                    + "). No automatic reset/retry performed. Check the isolated demo setup; credentials are never printed.");
            System.exit(1);
        }
    }
}
