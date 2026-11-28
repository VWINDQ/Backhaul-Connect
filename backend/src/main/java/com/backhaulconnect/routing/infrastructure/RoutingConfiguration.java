package com.backhaulconnect.routing.infrastructure;

import com.backhaulconnect.booking.domain.validation.RoutingService;
import com.backhaulconnect.booking.infrastructure.UnavailableRoutingService;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableConfigurationProperties(RoutingProperties.class)
public class RoutingConfiguration {
    @Bean
    RoutingService configuredRouting(RoutingProperties properties, ObjectMapper json, Clock clock) {
        return switch (properties.mode()) {
            case DISABLED -> new UnavailableRoutingService();
            case FIXTURE -> new FixtureRoutingService(properties.fixtureResource(), json, clock);
            case LIVE -> new OsrmRoutingService(properties, json, clock);
        };
    }
}
