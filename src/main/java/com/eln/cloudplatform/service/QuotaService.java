package com.eln.cloudplatform.service;

import com.eln.cloudplatform.dto.TenantDtos.QuotaResponse;
import com.eln.cloudplatform.dto.TenantDtos.TypeQuota;
import com.eln.cloudplatform.exception.ConflictException;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.Tenant;
import com.eln.cloudplatform.repository.ServiceInstanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * Plan quota enforcement. Terminated instances do not consume quota, so
 * terminating an instance immediately frees room for a new deployment.
 */
@Service
@Transactional(readOnly = true)
public class QuotaService {

    private final ServiceInstanceRepository instances;

    public QuotaService(ServiceInstanceRepository instances) {
        this.instances = instances;
    }

    public long totalUsed(Long tenantId) {
        return instances.countByTenantIdAndStateNot(tenantId, InstanceState.TERMINATED);
    }

    public long usedOfType(Long tenantId, InstanceType type) {
        return instances.countByTenantIdAndTypeAndStateNot(tenantId, type, InstanceState.TERMINATED);
    }

    public void assertCanProvision(Tenant tenant, InstanceType type) {
        long total = totalUsed(tenant.getId());
        if (total >= tenant.getPlanTier().getMaxInstances()) {
            throw new ConflictException("Quota exceeded for tenant " + tenant.getName()
                    + ": plan " + tenant.getPlanTier() + " allows "
                    + tenant.getPlanTier().getMaxInstances() + " instances, " + total + " in use");
        }
        long ofType = usedOfType(tenant.getId(), type);
        if (ofType >= tenant.getPlanTier().getMaxInstancesPerType()) {
            throw new ConflictException("Quota exceeded for tenant " + tenant.getName()
                    + ": plan " + tenant.getPlanTier() + " allows "
                    + tenant.getPlanTier().getMaxInstancesPerType() + " " + type
                    + " instances, " + ofType + " in use");
        }
    }

    public QuotaResponse usage(Tenant tenant) {
        List<TypeQuota> byType = Arrays.stream(InstanceType.values())
                .map(type -> new TypeQuota(type, usedOfType(tenant.getId(), type),
                        tenant.getPlanTier().getMaxInstancesPerType()))
                .toList();
        return new QuotaResponse(tenant.getId(), tenant.getPlanTier(),
                totalUsed(tenant.getId()), tenant.getPlanTier().getMaxInstances(), byType);
    }
}
