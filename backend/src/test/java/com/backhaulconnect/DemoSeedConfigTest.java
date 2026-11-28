package com.backhaulconnect;

import com.backhaulconnect.demo.application.DemoSeedConfig;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DemoSeedConfigTest {
    static Map<String,String> variables(String url,String user,String password) {
        var env=new HashMap<String,String>();
        env.put("BACKHAUL_DEMO_SEED","SYNTHETIC_ONLY");env.put("BACKHAUL_DEMO_DB_URL",url);
        env.put("BACKHAUL_DEMO_DB_USER",user);env.put("BACKHAUL_DEMO_DB_PASSWORD",password);
        env.put("BACKHAUL_DEMO_QUOTE_SECRET",Base64.getEncoder().encodeToString(new java.security.SecureRandom().generateSeed(32)));
        for(String role:List.of("CARRIER","SHIPPER","ADMIN")) {
            env.put("BACKHAUL_DEMO_"+role+"_EMAIL","demo-"+role.toLowerCase(Locale.ROOT)+"@example.invalid");
            env.put("BACKHAUL_DEMO_"+role+"_PASSWORD",UUID.randomUUID().toString());
            env.put("BACKHAUL_DEMO_"+role+"_PHONE","+66812345678");
        }
        return env;
    }
    @Test void explicitOptInLocalDatabaseAndIndependentEnvironmentCredentialsAreRequired() {
        var env=variables("jdbc:mysql://127.0.0.1:13307/backhaul_demo_unit","demo","not-a-real-password");
        var config=DemoSeedConfig.from(env);
        assertEquals("backhaul_demo_unit",config.databaseName());assertTrue(config.databaseUrl().contains("connectionTimeZone=UTC"));
        assertFalse(config.toString().contains(env.get("BACKHAUL_DEMO_DB_PASSWORD")));
        assertFalse(config.carrier().toString().contains(config.carrier().password()));
        env.remove("BACKHAUL_DEMO_SEED");assertThrows(IllegalArgumentException.class,()->DemoSeedConfig.from(env));
    }
    @Test void remoteProductionUnexpectedJdbcOptionsAndDeploymentProfilesAreRejectedBeforeConnection() {
        for(String url:List.of("jdbc:mysql://remote.example.invalid:3306/backhaul_demo_test",
                "jdbc:mysql://127.0.0.1:13307/production", "jdbc:mysql://localhost:13307/backhaul_demo_test?allowLoadLocalInfile=true",
                "jdbc:mysql://user:secret@localhost:13307/backhaul_demo_test", "jdbc:mysql://localhost:13307/backhaul_demo_test#fragment"))
            assertThrows(IllegalArgumentException.class,()->DemoSeedConfig.from(variables(url,"demo","not-a-real-password")));
        var env=variables("jdbc:mysql://localhost:13307/backhaul_demo_unit","demo","not-a-real-password");
        env.put("SPRING_PROFILES_ACTIVE","production");assertThrows(IllegalArgumentException.class,()->DemoSeedConfig.from(env));
        env.remove("SPRING_PROFILES_ACTIVE");env.put("BACKHAUL_ENV","PRODUCTION");assertThrows(IllegalArgumentException.class,()->DemoSeedConfig.from(env));
    }
    @Test void incompleteOrNonSyntheticAccountsAndWeakQuoteKeysAreRejected() {
        var env=variables("jdbc:mysql://localhost:13307/backhaul_demo_unit","demo","not-a-real-password");
        env.put("BACKHAUL_DEMO_SHIPPER_EMAIL","real@example.com");assertThrows(IllegalArgumentException.class,()->DemoSeedConfig.from(env));
        env.put("BACKHAUL_DEMO_SHIPPER_EMAIL",env.get("BACKHAUL_DEMO_CARRIER_EMAIL"));assertThrows(IllegalArgumentException.class,()->DemoSeedConfig.from(env));
        env.put("BACKHAUL_DEMO_SHIPPER_EMAIL","demo-shipper@example.invalid");env.put("BACKHAUL_DEMO_QUOTE_SECRET",Base64.getEncoder().encodeToString(new byte[16]));
        assertThrows(IllegalArgumentException.class,()->DemoSeedConfig.from(env));
    }
}
