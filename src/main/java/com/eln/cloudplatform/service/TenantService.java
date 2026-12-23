package com.eln.cloudplatform.service;

import com.eln.cloudplatform.dto.TenantDtos.TenantRequest;
import com.eln.cloudplatform.dto.TenantDtos.TenantUpdateRequest;
import com.eln.cloudplatform.exception.ConflictException;
import com.eln.cloudplatform.exception.NotFoundException;
import com.eln.cloudplatform.model.Tenant;
import com.eln.cloudplatform.repository.TenantRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TenantService {

    private final TenantRepository tenants;

    public TenantService(TenantRepository tenants) {
        this.tenants = tenants;
    }

    public Tenant create(TenantRequest request) {
        if (tenants.existsByName(request.name())) {
            throw new ConflictException("Tenant name already exists: " + request.name());
        }
        return tenants.save(new Tenant(request.name(), request.planTier()));
    }

    @Transactional(readOnly = true)
    public Tenant get(Long id) {
        return tenants.findById(id)
                .orElseThrow(() -> new NotFoundException("Tenant not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<Tenant> list(Pageable pageable) {
        return tenants.findAll(pageable);
    }

    public Tenant update(Long id, TenantUpdateRequest request) {
        Tenant tenant = get(id);
        if (request.planTier() != null) {
            tenant.setPlanTier(request.planTier());
        }
        if (request.status() != null) {
            tenant.setStatus(request.status());
        }
        return tenants.save(tenant);
    }
}
