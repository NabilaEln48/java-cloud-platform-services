package com.eln.cloudplatform.service;

import com.eln.cloudplatform.dto.StatsDto;
import com.eln.cloudplatform.model.DeploymentStatus;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.Region;
import com.eln.cloudplatform.repository.DeploymentRepository;
import com.eln.cloudplatform.repository.RegionRepository;
import com.eln.cloudplatform.repository.ServiceInstanceRepository;
import com.eln.cloudplatform.repository.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class StatsService {

    private final TenantRepository tenants;
    private final ServiceInstanceRepository instances;
    private final DeploymentRepository deployments;
    private final RegionRepository regions;
    private final RegionService regionService;

    public StatsService(TenantRepository tenants, ServiceInstanceRepository instances,
                        DeploymentRepository deployments, RegionRepository regions,
                        RegionService regionService) {
        this.tenants = tenants;
        this.instances = instances;
        this.deployments = deployments;
        this.regions = regions;
        this.regionService = regionService;
    }

    public StatsDto stats() {
        Map<InstanceState, Long> byState = Arrays.stream(InstanceState.values())
                .collect(Collectors.toMap(s -> s, instances::countByState,
                        (a, b) -> a, () -> new EnumMap<>(InstanceState.class)));
        Map<InstanceType, Long> byType = Arrays.stream(InstanceType.values())
                .collect(Collectors.toMap(t -> t, instances::countByType,
                        (a, b) -> a, () -> new EnumMap<>(InstanceType.class)));
        Map<DeploymentStatus, Long> byStatus = Arrays.stream(DeploymentStatus.values())
                .collect(Collectors.toMap(s -> s, deployments::countByStatus,
                        (a, b) -> a, () -> new EnumMap<>(DeploymentStatus.class)));
        List<StatsDto.RegionUtilization> utilization = regions.findAll().stream()
                .map(this::utilization)
                .toList();
        return new StatsDto(tenants.count(), instances.count(),
                byState, byType, byStatus, utilization);
    }

    private StatsDto.RegionUtilization utilization(Region region) {
        long used = regionService.usedUnits(region.getId());
        double percent = region.getCapacityUnits() == 0 ? 0.0
                : Math.round(used * 10000.0 / region.getCapacityUnits()) / 100.0;
        return new StatsDto.RegionUtilization(region.getCode(),
                region.getCapacityUnits(), used, percent);
    }
}
