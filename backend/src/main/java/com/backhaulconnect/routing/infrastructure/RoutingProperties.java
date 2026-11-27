package com.backhaulconnect.routing.infrastructure;

import java.net.URI;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("backhaul.routing")
public record RoutingProperties(
        @DefaultValue("DISABLED") Mode mode,
        @DefaultValue("") String baseUrl,
        @DefaultValue("driving") String profile,
        @DefaultValue("2000") int connectTimeoutMs,
        @DefaultValue("5000") int requestTimeoutMs,
        @DefaultValue("15000") int comparisonTimeoutMs,
        @DefaultValue("2000000") int maxResponseBytes,
        @DefaultValue("0") int retries,
        @DefaultValue("1") int concurrency,
        @DefaultValue("1000") int queueTimeoutMs,
        @DefaultValue("1100") int minimumIntervalMs,
        @DefaultValue("routing/phase5-demo.json") String fixtureResource) {
    public enum Mode {DISABLED, LIVE, FIXTURE}

    public RoutingProperties {
        if (mode == null || profile == null || !profile.matches("[A-Za-z0-9_-]{1,40}"))
            throw new IllegalArgumentException("Invalid routing mode/profile");
        range(connectTimeoutMs, 100, 10000);
        range(requestTimeoutMs, 100, 30000);
        range(comparisonTimeoutMs, 1000, 60000);
        range(maxResponseBytes, 1024, 10000000);
        range(retries, 0, 1);
        range(concurrency, 1, 4);
        range(queueTimeoutMs, 1, 5000);
        range(minimumIntervalMs, 0, 10000);
        if (mode == Mode.LIVE) {
            URI uri = URI.create(baseUrl);
            if (!Set.of("http", "https").contains(uri.getScheme()) || uri.getHost() == null
                    || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null)
                throw new IllegalArgumentException("Routing base URL must be a server-configured HTTP(S) origin/path");
            if (Set.of("router.project-osrm.org", "routing.openstreetmap.de").contains(uri.getHost())
                    && (minimumIntervalMs < 1000 || concurrency != 1))
                throw new IllegalArgumentException("Public demo requires <=1 request/second and concurrency1");
        }
    }

    private static void range(int value, int minimum, int maximum) {
        if (value < minimum || value > maximum) throw new IllegalArgumentException("Routing bound out of range");
    }
}
