package com.eln.cloudplatform.dto;

import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.PlanTier;
import com.eln.cloudplatform.model.Tenant;
import com.eln.cloudplatform.model.TenantStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class TenantDtos {
    private TenantDtos() {
    }

    public record TenantRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull PlanTier planTier) {
    }

    public record TenantUpdateRequest(
            PlanTier planTier,
            TenantStatus status) {
    }

    public record TenantResponse(Long id, String name, PlanTier planTier,
                                 TenantStatus status, Instant createdAt) {
        public static TenantResponse from(Tenant t) {
            return new TenantResponse(t.getId(), t.getName(), t.getPlanTier(),
                    t.getStatus(), t.getCreatedAt());
        }
    }

    public record TypeQuota(InstanceType type, long used, int limit) {
    }

    public record QuotaResponse(Long tenantId, PlanTier planTier,
                                long totalUsed, int totalLimit,
                                List<TypeQuota> byType) {
    }
}
