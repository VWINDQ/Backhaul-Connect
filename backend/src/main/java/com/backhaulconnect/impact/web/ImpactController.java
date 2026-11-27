package com.backhaulconnect.impact.web;

import com.backhaulconnect.impact.application.ImpactService;
import com.backhaulconnect.shared.domain.Checks;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/impact")
public final class ImpactController {
    private final ImpactService service;private final ImpactProjection projection;
    public ImpactController(ImpactService service,ImpactProjection projection) {this.service=service;this.projection=projection;}
    @GetMapping("/me") public ImpactProjection.ImpactView own(@RequestParam String from,@RequestParam String to) {
        return projection.view(service.summary(Checks.timestamp(from,"from"),Checks.timestamp(to,"to"),false));
    }
}
