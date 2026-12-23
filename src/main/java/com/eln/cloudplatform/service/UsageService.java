package com.eln.cloudplatform.service;

import com.eln.cloudplatform.dto.UsageDtos.MonthlyUsageSummary;
import com.eln.cloudplatform.dto.UsageDtos.UsageRequest;
import com.eln.cloudplatform.exception.ConflictException;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.ServiceInstance;
import com.eln.cloudplatform.model.UsageEvent;
import com.eln.cloudplatform.model.UsageMetric;
import com.eln.cloudplatform.repository.UsageEventRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class UsageService {

    private final UsageEventRepository usage;
    private final InstanceService instanceService;
    private final TenantService tenantService;

    public UsageService(UsageEventRepository usage, InstanceService instanceService,
                        TenantService tenantService) {
        this.usage = usage;
        this.instanceService = instanceService;
        this.tenantService = tenantService;
    }

    public UsageEvent record(UsageRequest request) {
        ServiceInstance instance = instanceService.get(request.instanceId());
        if (instance.getState() == InstanceState.TERMINATED) {
            throw new ConflictException("Cannot record usage for terminated instance "
                    + instance.getId());
        }
        Instant recordedAt = request.recordedAt() != null ? request.recordedAt() : Instant.now();
        return usage.save(new UsageEvent(instance, request.metric(), request.quantity(), recordedAt));
    }

    @Transactional(readOnly = true)
    public Page<UsageEvent> search(Long instanceId, Long tenantId,
                                   UsageMetric metric, Pageable pageable) {
        return usage.search(instanceId, tenantId, metric, pageable);
    }

    @Transactional(readOnly = true)
    public List<UsageEvent> eventsForMonth(Long tenantId, YearMonth month) {
        Instant from = month.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant to = month.plusMonths(1).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        return usage.findByTenantIdAndRecordedAtGreaterThanEqualAndRecordedAtLessThan(
                tenantId, from, to);
    }

    /** Monthly totals per metric, plus the same totals broken down by instance type. */
    @Transactional(readOnly = true)
    public MonthlyUsageSummary monthlySummary(Long tenantId, YearMonth month) {
        tenantService.get(tenantId);
        List<UsageEvent> events = eventsForMonth(tenantId, month);
        Map<UsageMetric, Double> byMetric = new EnumMap<>(UsageMetric.class);
        Map<InstanceType, Map<UsageMetric, Double>> byType = new EnumMap<>(InstanceType.class);
        for (UsageEvent event : events) {
            byMetric.merge(event.getMetric(), event.getQuantity(), Double::sum);
            byType.computeIfAbsent(event.getInstance().getType(),
                            t -> new EnumMap<>(UsageMetric.class))
                    .merge(event.getMetric(), event.getQuantity(), Double::sum);
        }
        return new MonthlyUsageSummary(tenantId, month.toString(), byMetric, byType, events.size());
    }
}
