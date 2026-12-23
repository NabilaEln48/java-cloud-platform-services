package com.eln.cloudplatform.service;

import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.SizeTier;
import com.eln.cloudplatform.model.UsageMetric;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

/**
 * Example pricing used for cost estimation. These are illustrative rates
 * defined in code for this project, not quotes from any real provider.
 * Instance price = base hourly rate for the type x size multiplier.
 * Monthly projection assumes 730 hours in a month.
 */
@Component
public class PricingCatalog {

    public static final int HOURS_PER_MONTH = 730;

    private final Map<InstanceType, Double> baseHourlyRates = new EnumMap<>(Map.of(
            InstanceType.COMPUTE, 0.050,
            InstanceType.STORAGE, 0.020,
            InstanceType.DATABASE, 0.080,
            InstanceType.QUEUE, 0.030,
            InstanceType.CACHE, 0.040
    ));

    private final Map<UsageMetric, Double> usageRates = new EnumMap<>(Map.of(
            UsageMetric.CPU_HOURS, 0.050,
            UsageMetric.STORAGE_GB, 0.023,
            UsageMetric.REQUESTS, 0.000002
    ));

    public double hourlyRate(InstanceType type, SizeTier sizeTier) {
        return baseHourlyRates.get(type) * sizeTier.getPriceMultiplier();
    }

    public double monthlyInstanceCost(InstanceType type, SizeTier sizeTier) {
        return hourlyRate(type, sizeTier) * HOURS_PER_MONTH;
    }

    public double usageRate(UsageMetric metric) {
        return usageRates.get(metric);
    }

    public double usageCost(UsageMetric metric, double quantity) {
        return usageRates.get(metric) * quantity;
    }

    public Map<InstanceType, Double> baseHourlyRates() {
        return Map.copyOf(baseHourlyRates);
    }

    public Map<UsageMetric, Double> usageRates() {
        return Map.copyOf(usageRates);
    }
}
