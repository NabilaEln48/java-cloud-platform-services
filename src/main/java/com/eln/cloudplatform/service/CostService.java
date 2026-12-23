package com.eln.cloudplatform.service;

import com.eln.cloudplatform.dto.UsageDtos.CostEstimate;
import com.eln.cloudplatform.dto.UsageDtos.InstanceCost;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.ServiceInstance;
import com.eln.cloudplatform.model.UsageEvent;
import com.eln.cloudplatform.model.UsageMetric;
import com.eln.cloudplatform.repository.ServiceInstanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Monthly cost estimate for a tenant: projected instance cost for every
 * RUNNING instance (hourly example rate x 730 hours) plus the metered
 * usage cost recorded in the requested month.
 */
@Service
@Transactional(readOnly = true)
public class CostService {

    private final ServiceInstanceRepository instances;
    private final UsageService usageService;
    private final TenantService tenantService;
    private final PricingCatalog pricing;

    public CostService(ServiceInstanceRepository instances, UsageService usageService,
                       TenantService tenantService, PricingCatalog pricing) {
        this.instances = instances;
        this.usageService = usageService;
        this.tenantService = tenantService;
        this.pricing = pricing;
    }

    public CostEstimate estimate(Long tenantId, YearMonth month) {
        tenantService.get(tenantId);
        List<ServiceInstance> running =
                instances.findByTenantIdAndState(tenantId, InstanceState.RUNNING);
        List<InstanceCost> instanceCosts = running.stream()
                .map(i -> new InstanceCost(i.getId(), i.getName(), i.getType(),
                        i.getSizeTier().name(),
                        round(pricing.hourlyRate(i.getType(), i.getSizeTier())),
                        round(pricing.monthlyInstanceCost(i.getType(), i.getSizeTier()))))
                .toList();
        double instancesTotal = instanceCosts.stream()
                .mapToDouble(InstanceCost::monthlyEstimate).sum();

        Map<UsageMetric, Double> usageCost = new EnumMap<>(UsageMetric.class);
        for (UsageEvent event : usageService.eventsForMonth(tenantId, month)) {
            usageCost.merge(event.getMetric(),
                    pricing.usageCost(event.getMetric(), event.getQuantity()), Double::sum);
        }
        usageCost.replaceAll((metric, cost) -> round(cost));
        double usageTotal = usageCost.values().stream().mapToDouble(Double::doubleValue).sum();

        return new CostEstimate(tenantId, month.toString(), "USD", instanceCosts,
                round(instancesTotal), usageCost, round(usageTotal),
                round(instancesTotal + usageTotal));
    }

    static double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
