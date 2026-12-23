package com.eln.cloudplatform.dto;

import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.ServiceInstance;
import com.eln.cloudplatform.model.SizeTier;

import java.time.Instant;

public final class InstanceDtos {
    private InstanceDtos() {
    }

    public record InstanceResponse(Long id, String name, Long tenantId, String regionCode,
                                   InstanceType type, SizeTier sizeTier, InstanceState state,
                                   String version, Instant createdAt, Instant updatedAt) {
        public static InstanceResponse from(ServiceInstance i) {
            return new InstanceResponse(i.getId(), i.getName(), i.getTenant().getId(),
                    i.getRegion().getCode(), i.getType(), i.getSizeTier(), i.getState(),
                    i.getVersion(), i.getCreatedAt(), i.getUpdatedAt());
        }
    }
}
