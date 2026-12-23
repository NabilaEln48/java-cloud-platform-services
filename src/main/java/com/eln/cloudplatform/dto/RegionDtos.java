package com.eln.cloudplatform.dto;

import com.eln.cloudplatform.model.Region;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class RegionDtos {
    private RegionDtos() {
    }

    public record RegionRequest(
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 100) String name,
            @Positive int capacityUnits) {
    }

    public record RegionResponse(Long id, String code, String name,
                                 int capacityUnits, long usedUnits, boolean active) {
        public static RegionResponse from(Region r, long usedUnits) {
            return new RegionResponse(r.getId(), r.getCode(), r.getName(),
                    r.getCapacityUnits(), usedUnits, r.isActive());
        }
    }
}
