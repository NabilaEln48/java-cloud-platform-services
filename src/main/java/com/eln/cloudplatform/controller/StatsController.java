package com.eln.cloudplatform.controller;

import com.eln.cloudplatform.dto.StatsDto;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.SizeTier;
import com.eln.cloudplatform.model.UsageMetric;
import com.eln.cloudplatform.service.PricingCatalog;
import com.eln.cloudplatform.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class StatsController {

    private final StatsService statsService;
    private final PricingCatalog pricing;

    public StatsController(StatsService statsService, PricingCatalog pricing) {
        this.statsService = statsService;
        this.pricing = pricing;
    }

    @GetMapping("/stats")
    public StatsDto stats() {
        return statsService.stats();
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "java-cloud-platform-services");
    }

    /** Example pricing table backing the cost estimator. */
    @GetMapping("/pricing")
    public Map<String, Object> pricing() {
        Map<String, Object> hourly = new LinkedHashMap<>();
        for (InstanceType type : InstanceType.values()) {
            Map<String, Double> bySize = new LinkedHashMap<>();
            for (SizeTier size : SizeTier.values()) {
                bySize.put(size.name(), pricing.hourlyRate(type, size));
            }
            hourly.put(type.name(), bySize);
        }
        Map<String, Double> usage = new LinkedHashMap<>();
        for (UsageMetric metric : UsageMetric.values()) {
            usage.put(metric.name(), pricing.usageRate(metric));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("currency", "USD");
        body.put("note", "Example pricing defined in code for estimation only");
        body.put("hoursPerMonth", PricingCatalog.HOURS_PER_MONTH);
        body.put("instanceHourlyRates", hourly);
        body.put("usageRatesPerUnit", usage);
        return body;
    }
}
