package com.eln.cloudplatform.dto;

import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.UsageEvent;
import com.eln.cloudplatform.model.UsageMetric;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class UsageDtos {
    private UsageDtos() {
    }

    public record UsageRequest(
            @NotNull Long instanceId,
            @NotNull UsageMetric metric,
            @Positive double quantity,
            Instant recordedAt) {
    }

    public record UsageResponse(Long id, Long instanceId, Long tenantId,
                                UsageMetric metric, double quantity, Instant recordedAt) {
        public static UsageResponse from(UsageEvent u) {
            return new UsageResponse(u.getId(), u.getInstance().getId(), u.getTenant().getId(),
                    u.getMetric(), u.getQuantity(), u.getRecordedAt());
        }
    }

    public record MonthlyUsageSummary(Long tenantId, String month,
                                      Map<UsageMetric, Double> totalByMetric,
                                      Map<InstanceType, Map<UsageMetric, Double>> byInstanceType,
                                      long eventCount) {
    }

    public record InstanceCost(Long instanceId, String instanceName, InstanceType type,
                               String sizeTier, double hourlyRate, double monthlyEstimate) {
    }

    public record CostEstimate(Long tenantId, String month, String currency,
                               List<InstanceCost> runningInstances,
                               double instancesMonthlyEstimate,
                               Map<UsageMetric, Double> usageCostByMetric,
                               double usageCostTotal,
                               double totalMonthlyEstimate) {
    }
}
