package com.backhaulconnect.demo.application;

import com.backhaulconnect.shared.domain.Checks;
import java.net.URI;
import java.util.*;

/** Operator-only configuration. Never include this object or its environment in logs. */
public record DemoSeedConfig(String databaseUrl, String databaseName, String databaseUser, String databasePassword,
                             String quoteSecret, Credentials carrier, Credentials shipper, Credentials administrator) {
    public record Credentials(String email, String password, String phone) {
        @Override public String toString() { return "Credentials[redacted]"; }
    }
    @Override public String toString() { return "DemoSeedConfig[redacted]"; }

    private static String required(Map<String,String> env, String key) {
        String value = env.get(key);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing " + key);
        return value;
    }
    private static Credentials account(Map<String,String> env, String role) {
        String prefix = "BACKHAUL_DEMO_" + role + "_";
        String email = Checks.email(required(env, prefix + "EMAIL"));
        if (!email.endsWith("@example.invalid")) throw new IllegalArgumentException("Demo emails must use @example.invalid");
        String password = required(env, prefix + "PASSWORD");
        Checks.password(password);
        return new Credentials(email, password, Checks.phone(required(env, prefix + "PHONE")));
    }
    public static DemoSeedConfig from(Map<String,String> env) {
        if (!"SYNTHETIC_ONLY".equals(env.get("BACKHAUL_DEMO_SEED")))
            throw new IllegalArgumentException("Explicit BACKHAUL_DEMO_SEED=SYNTHETIC_ONLY required");
        if (!env.getOrDefault("SPRING_PROFILES_ACTIVE", "").isBlank()
                || env.getOrDefault("BACKHAUL_ENV", "").toLowerCase(Locale.ROOT).contains("prod"))
            throw new IllegalArgumentException("Seed requires an isolated process without deployment profiles");
        String url = required(env, "BACKHAUL_DEMO_DB_URL");
        if (!url.startsWith("jdbc:mysql://")) throw new IllegalArgumentException("Local MySQL demo URL required");
        URI uri = URI.create(url.substring(5));
        if (uri.getHost() == null || !Set.of("localhost", "127.0.0.1", "[::1]", "::1").contains(uri.getHost())
                || uri.getPort() < 1 || uri.getPort() > 65535 || uri.getUserInfo() != null || uri.getFragment() != null
                || uri.getPath() == null || !uri.getPath().matches("/backhaul_demo_[a-z0-9_]{1,40}"))
            throw new IllegalArgumentException("Only explicit loopback port/backhaul_demo_* database is permitted");
        var allowed = Map.of("connectionTimeZone", "UTC", "forceConnectionTimeZoneToSession", "true",
                "useSSL", "false", "allowPublicKeyRetrieval", "true");
        if (uri.getQuery() != null) for (String option : uri.getQuery().split("&", -1)) {
            String[] pair = option.split("=", -1);
            if (pair.length != 2 || !pair[1].equals(allowed.get(pair[0])))
                throw new IllegalArgumentException("Unexpected demo JDBC option");
        }
        String canonicalUrl = url.split("\\?", 2)[0] + "?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true&useSSL=false&allowPublicKeyRetrieval=true";
        String secret = required(env, "BACKHAUL_DEMO_QUOTE_SECRET");
        if (Base64.getDecoder().decode(secret).length < 32) throw new IllegalArgumentException("Demo quote key must contain >=32 random bytes");
        var carrier = account(env, "CARRIER");var shipper = account(env, "SHIPPER");var admin = account(env, "ADMIN");
        if (Set.of(carrier.email(), shipper.email(), admin.email()).size() != 3)
            throw new IllegalArgumentException("Demo role emails must be distinct");
        return new DemoSeedConfig(canonicalUrl, uri.getPath().substring(1), required(env, "BACKHAUL_DEMO_DB_USER"),
                required(env, "BACKHAUL_DEMO_DB_PASSWORD"), secret, carrier, shipper, admin);
    }
}
