package com.backhaulconnect.matching.infrastructure;

import com.backhaulconnect.matching.domain.*;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MatchingStrategyConfiguration {
    @Bean MatchingStrategy distanceMatchingStrategy() { return new DistanceMatchingStrategy(); }
    @Bean MatchingStrategy costMatchingStrategy() { return new CostMatchingStrategy(); }
    @Bean MatchingStrategy balancedMatchingStrategy() { return new BalancedMatchingStrategy(); }
    @Bean StrategyCatalog strategyCatalog(List<MatchingStrategy> strategies) { return new StrategyCatalog(strategies); }
}
