package com.backhaulconnect.shared.web;
import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.models.OpenAPI;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
@Configuration
public class Phase4OpenApi {
    @Bean OpenApiCustomizer explicitPhase4Contract(){
        final OpenAPI contract;
        try(var input=new ClassPathResource("openapi/phase4.json").getInputStream()){contract=Json31.mapper().readValue(input,OpenAPI.class);}
        catch(java.io.IOException | RuntimeException invalid){throw new IllegalStateException("Phase 4 API contract unavailable",invalid);}
        return api->{api.setOpenapi(contract.getOpenapi());api.setInfo(contract.getInfo());api.setServers(contract.getServers());api.setComponents(contract.getComponents());api.setPaths(contract.getPaths());};
    }
}
