package com.eln.cloudplatform.service;

import com.eln.cloudplatform.dto.DeploymentDtos.DeploymentRequest;
import com.eln.cloudplatform.exception.ConflictException;
import com.eln.cloudplatform.exception.NotFoundException;
import com.eln.cloudplatform.model.Deployment;
import com.eln.cloudplatform.model.DeploymentStatus;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.Region;
import com.eln.cloudplatform.model.ServiceInstance;
import com.eln.cloudplatform.model.Tenant;
import com.eln.cloudplatform.model.TenantStatus;
import com.eln.cloudplatform.repository.DeploymentRepository;
import com.eln.cloudplatform.repository.ServiceInstanceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Deployment orchestration. Creating a deployment validates the tenant,
 * plan quota and region capacity, creates the instance in PROVISIONING
 * and records each provisioning step. Provisioning is deterministic:
 * it either completes synchronously (autoComplete) or waits for an
 * explicit complete/fail call, which models an async provisioner
 * without randomness.
 */
@Service
@Transactional
public class DeploymentService {

    private final DeploymentRepository deployments;
    private final ServiceInstanceRepository instances;
    private final TenantService tenantService;
    private final RegionService regionService;
    private final QuotaService quotaService;

    public DeploymentService(DeploymentRepository deployments,
                             ServiceInstanceRepository instances,
                             TenantService tenantService,
                             RegionService regionService,
                             QuotaService quotaService) {
        this.deployments = deployments;
        this.instances = instances;
        this.tenantService = tenantService;
        this.regionService = regionService;
        this.quotaService = quotaService;
    }

    public Deployment create(DeploymentRequest request) {
        Tenant tenant = tenantService.get(request.tenantId());
        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new ConflictException("Tenant " + tenant.getName() + " is " + tenant.getStatus()
                    + " and cannot deploy");
        }
        Region region = regionService.getByCode(request.regionCode());
        if (!region.isActive()) {
            throw new ConflictException("Region " + region.getCode() + " is not active");
        }
        quotaService.assertCanProvision(tenant, request.type());
        regionService.assertCapacity(region, request.sizeTier().getCapacityUnits());
        if (instances.existsByTenantIdAndNameAndStateNot(
                tenant.getId(), request.instanceName(), InstanceState.TERMINATED)) {
            throw new ConflictException("Instance name already in use for tenant "
                    + tenant.getName() + ": " + request.instanceName());
        }

        ServiceInstance instance = instances.save(new ServiceInstance(
                request.instanceName(), tenant, region,
                request.type(), request.sizeTier(), request.version()));

        Deployment deployment = new Deployment(tenant, instance, request.version());
        deployment.setStatus(DeploymentStatus.RUNNING);
        deployment.setStartedAt(Instant.now());
        deployment.addStep("validated tenant quota for plan " + tenant.getPlanTier());
        deployment.addStep("reserved " + request.sizeTier().getCapacityUnits()
                + " capacity units in " + region.getCode());
        deployment.addStep("provisioning " + request.type() + " instance '"
                + request.instanceName() + "' version " + request.version());
        deployment = deployments.save(deployment);

        if (request.autoCompleteOrDefault()) {
            deployment = complete(deployment.getId());
        }
        return deployment;
    }

    @Transactional(readOnly = true)
    public Deployment get(Long id) {
        return deployments.findById(id)
                .orElseThrow(() -> new NotFoundException("Deployment not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<Deployment> search(Long tenantId, DeploymentStatus status, Pageable pageable) {
        return deployments.search(tenantId, status, pageable);
    }

    public Deployment complete(Long id) {
        Deployment deployment = get(id);
        assertRunning(deployment, "complete");
        deployment.addStep("instance health check passed");
        deployment.addStep("deployment succeeded");
        deployment.setStatus(DeploymentStatus.SUCCEEDED);
        deployment.setCompletedAt(Instant.now());
        ServiceInstance instance = deployment.getInstance();
        instance.setState(InstanceState.RUNNING);
        instances.save(instance);
        return deployments.save(deployment);
    }

    public Deployment fail(Long id, String reason) {
        Deployment deployment = get(id);
        assertRunning(deployment, "fail");
        String failureReason = (reason == null || reason.isBlank())
                ? "Provisioning failed" : reason;
        deployment.addStep("provisioning failed: " + failureReason);
        deployment.setStatus(DeploymentStatus.FAILED);
        deployment.setFailureReason(failureReason);
        deployment.setCompletedAt(Instant.now());
        ServiceInstance instance = deployment.getInstance();
        instance.setState(InstanceState.TERMINATED);
        instances.save(instance);
        return deployments.save(deployment);
    }

    private void assertRunning(Deployment deployment, String action) {
        if (deployment.getStatus() != DeploymentStatus.RUNNING
                && deployment.getStatus() != DeploymentStatus.PENDING) {
            throw new ConflictException("Cannot " + action + " deployment " + deployment.getId()
                    + " in status " + deployment.getStatus());
        }
    }
}
