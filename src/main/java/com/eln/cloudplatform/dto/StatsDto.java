package com.eln.cloudplatform.dto;

import com.eln.cloudplatform.model.DeploymentStatus;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;

import java.util.List;
import java.util.Map;

public record StatsDto(
        long tenantCount,
        long instanceCount,
        Map<InstanceState, Long> instancesByState,
        Map<InstanceType, Long> instancesByType,
        Map<DeploymentStatus, Long> deploymentsByStatus,
        List<RegionUtilization> regions) {

    public record RegionUtilization(String code, int capacityUnits,
                                    long usedUnits, double utilizationPercent) {
    }
}
