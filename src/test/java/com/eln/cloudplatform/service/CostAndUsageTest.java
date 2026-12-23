package com.eln.cloudplatform.service;

import com.eln.cloudplatform.dto.DeploymentDtos.DeploymentRequest;
import com.eln.cloudplatform.dto.TenantDtos.TenantRequest;
import com.eln.cloudplatform.dto.UsageDtos.CostEstimate;
import com.eln.cloudplatform.dto.UsageDtos.MonthlyUsageSummary;
import com.eln.cloudplatform.dto.UsageDtos.UsageRequest;
import com.eln.cloudplatform.model.Deployment;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.PlanTier;
import com.eln.cloudplatform.model.SizeTier;
import com.eln.cloudplatform.model.Tenant;
import com.eln.cloudplatform.model.UsageMetric;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.time.YearMonth;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class CostAndUsageTest {

    @Autowired TenantService tenantService;
    @Autowired DeploymentService deploymentService;
    @Autowired UsageService usageService;
    @Autowired CostService costService;
    @Autowired InstanceService instanceService;

    private Tenant newTenant() {
        return tenantService.create(new TenantRequest("t-" + UUID.randomUUID(), PlanTier.PRO));
    }

    private Deployment deploy(Tenant tenant, String name, InstanceType type, SizeTier size) {
        return deploymentService.create(new DeploymentRequest(tenant.getId(), "us-east-1",
                name, type, size, "1.0.0", true));
    }

    @Test
    void pricingCatalogMath() {
        PricingCatalog pricing = new PricingCatalog();
        assertEquals(0.05, pricing.hourlyRate(InstanceType.COMPUTE, SizeTier.SMALL), 1e-9);
        assertEquals(0.20, pricing.hourlyRate(InstanceType.COMPUTE, SizeTier.LARGE), 1e-9);
        assertEquals(0.64, pricing.hourlyRate(InstanceType.DATABASE, SizeTier.XLARGE), 1e-9);
        assertEquals(36.5, pricing.monthlyInstanceCost(InstanceType.COMPUTE, SizeTier.SMALL), 1e-9);
        assertEquals(2.3, pricing.usageCost(UsageMetric.STORAGE_GB, 100), 1e-9);
        assertEquals(2.0, pricing.usageCost(UsageMetric.REQUESTS, 1_000_000), 1e-9);
    }

    @Test
    void costEstimateCombinesRunningInstancesAndMeteredUsage() {
        Tenant tenant = newTenant();
        Deployment compute = deploy(tenant, "api", InstanceType.COMPUTE, SizeTier.SMALL);
        deploy(tenant, "db", InstanceType.DATABASE, SizeTier.MEDIUM);
        YearMonth month = YearMonth.now(java.time.ZoneOffset.UTC);
        usageService.record(new UsageRequest(compute.getInstance().getId(),
                UsageMetric.CPU_HOURS, 10.0, Instant.now()));

        CostEstimate estimate = costService.estimate(tenant.getId(), month);
        // COMPUTE SMALL: 0.05*730 = 36.5 ; DATABASE MEDIUM: 0.08*2*730 = 116.8
        assertEquals(153.3, estimate.instancesMonthlyEstimate(), 1e-9);
        // 10 CPU hours at 0.05 = 0.5
        assertEquals(0.5, estimate.usageCostTotal(), 1e-9);
        assertEquals(153.8, estimate.totalMonthlyEstimate(), 1e-9);
        assertEquals(2, estimate.runningInstances().size());
    }

    @Test
    void stoppedInstancesAreExcludedFromInstanceCost() {
        Tenant tenant = newTenant();
        Deployment compute = deploy(tenant, "api", InstanceType.COMPUTE, SizeTier.SMALL);
        YearMonth month = YearMonth.now(java.time.ZoneOffset.UTC);
        assertEquals(36.5, costService.estimate(tenant.getId(), month)
                .instancesMonthlyEstimate(), 1e-9);
        Deployment queue = deploy(tenant, "jobs", InstanceType.QUEUE, SizeTier.SMALL);
        CostEstimate both = costService.estimate(tenant.getId(), month);
        assertEquals(2, both.runningInstances().size());
        instanceService.stop(queue.getInstance().getId());
        CostEstimate after = costService.estimate(tenant.getId(), month);
        assertEquals(1, after.runningInstances().size());
        assertEquals(compute.getInstance().getId(), after.runningInstances().get(0).instanceId());
        assertEquals(36.5, after.instancesMonthlyEstimate(), 1e-9);
    }

    @Test
    void monthlyUsageAggregatesByMetricAndTypeAndIgnoresOtherMonths() {
        Tenant tenant = newTenant();
        Deployment compute = deploy(tenant, "api", InstanceType.COMPUTE, SizeTier.SMALL);
        Deployment db = deploy(tenant, "db", InstanceType.DATABASE, SizeTier.SMALL);
        YearMonth month = YearMonth.of(2026, 12);
        Instant inMonth = Instant.parse("2026-12-10T12:00:00Z");
        Instant otherMonth = Instant.parse("2026-11-10T12:00:00Z");
        usageService.record(new UsageRequest(compute.getInstance().getId(),
                UsageMetric.CPU_HOURS, 5.0, inMonth));
        usageService.record(new UsageRequest(compute.getInstance().getId(),
                UsageMetric.CPU_HOURS, 7.0, inMonth));
        usageService.record(new UsageRequest(db.getInstance().getId(),
                UsageMetric.STORAGE_GB, 100.0, inMonth));
        usageService.record(new UsageRequest(db.getInstance().getId(),
                UsageMetric.CPU_HOURS, 99.0, otherMonth));

        MonthlyUsageSummary summary = usageService.monthlySummary(tenant.getId(), month);
        assertEquals(3, summary.eventCount());
        assertEquals(12.0, summary.totalByMetric().get(UsageMetric.CPU_HOURS), 1e-9);
        assertEquals(100.0, summary.totalByMetric().get(UsageMetric.STORAGE_GB), 1e-9);
        assertEquals(12.0, summary.byInstanceType().get(InstanceType.COMPUTE)
                .get(UsageMetric.CPU_HOURS), 1e-9);
        assertEquals(100.0, summary.byInstanceType().get(InstanceType.DATABASE)
                .get(UsageMetric.STORAGE_GB), 1e-9);
    }
}
