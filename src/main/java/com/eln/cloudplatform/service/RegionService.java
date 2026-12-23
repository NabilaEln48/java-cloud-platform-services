package com.eln.cloudplatform.service;

import com.eln.cloudplatform.dto.RegionDtos.RegionRequest;
import com.eln.cloudplatform.exception.ConflictException;
import com.eln.cloudplatform.exception.NotFoundException;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.Region;
import com.eln.cloudplatform.repository.RegionRepository;
import com.eln.cloudplatform.repository.ServiceInstanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class RegionService {

    private final RegionRepository regions;
    private final ServiceInstanceRepository instances;

    public RegionService(RegionRepository regions, ServiceInstanceRepository instances) {
        this.regions = regions;
        this.instances = instances;
    }

    public Region create(RegionRequest request) {
        if (regions.existsByCode(request.code())) {
            throw new ConflictException("Region code already exists: " + request.code());
        }
        return regions.save(new Region(request.code(), request.name(), request.capacityUnits()));
    }

    @Transactional(readOnly = true)
    public Region getByCode(String code) {
        return regions.findByCode(code)
                .orElseThrow(() -> new NotFoundException("Region not found: " + code));
    }

    @Transactional(readOnly = true)
    public List<Region> list() {
        return regions.findAll();
    }

    /** Capacity units consumed by non-terminated instances in the region. */
    @Transactional(readOnly = true)
    public long usedUnits(Long regionId) {
        return instances.findByRegionIdAndStateNot(regionId, InstanceState.TERMINATED).stream()
                .mapToLong(i -> i.getSizeTier().getCapacityUnits())
                .sum();
    }

    /** Rejects provisioning that would exceed the region capacity. */
    @Transactional(readOnly = true)
    public void assertCapacity(Region region, int additionalUnits) {
        long used = usedUnits(region.getId());
        if (used + additionalUnits > region.getCapacityUnits()) {
            throw new ConflictException("Region " + region.getCode() + " capacity exceeded: "
                    + used + "/" + region.getCapacityUnits() + " units used, requested "
                    + additionalUnits + " more");
        }
    }
}
