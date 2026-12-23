package com.eln.cloudplatform.service;

import com.eln.cloudplatform.dto.DeploymentDtos.DeploymentRequest;
import com.eln.cloudplatform.dto.TenantDtos.TenantRequest;
import com.eln.cloudplatform.exception.ConflictException;
import com.eln.cloudplatform.model.Deployment;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.PlanTier;
import com.eln.cloudplatform.model.ServiceInstance;
import com.eln.cloudplatform.model.SizeTier;
import com.eln.cloudplatform.model.Tenant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class QuotaAndLifecycleTest {

    @Autowired TenantService tenantService;
    @Autowired DeploymentService deploymentService;
    @Autowired InstanceService instanceService;
    @Autowired QuotaService quotaService;

    private Tenant newTenant(PlanTier plan) {
        return tenantService.create(new TenantRequest("t-" + UUID.randomUUID(), plan));
    }

    private Deployment deploy(Tenant tenant, String name, InstanceType type, boolean autoComplete) {
        return deploymentService.create(new DeploymentRequest(tenant.getId(), "ca-central-1",
                name, type, SizeTier.SMALL, "1.0.0", autoComplete));
    }

    @Test
    void freePlanTotalQuotaIsEnforced() {
        Tenant tenant = newTenant(PlanTier.FREE);
        deploy(tenant, "a", InstanceType.COMPUTE, true);
        deploy(tenant, "b", InstanceType.STORAGE, true);
        deploy(tenant, "c", InstanceType.QUEUE, true);
        ConflictException ex = assertThrows(ConflictException.class,
                () -> deploy(tenant, "d", InstanceType.CACHE, true));
        assertTrue(ex.getMessage().contains("Quota exceeded"));
        assertEquals(3, quotaService.usage(tenant).totalUsed());
        assertEquals(3, quotaService.usage(tenant).totalLimit());
    }

    @Test
    void perTypeQuotaIsEnforcedBeforeTotalQuota() {
        Tenant tenant = newTenant(PlanTier.FREE);
        deploy(tenant, "c1", InstanceType.COMPUTE, true);
        deploy(tenant, "c2", InstanceType.COMPUTE, true);
        ConflictException ex = assertThrows(ConflictException.class,
                () -> deploy(tenant, "c3", InstanceType.COMPUTE, true));
        assertTrue(ex.getMessage().contains("COMPUTE"));
    }

    @Test
    void terminatingAnInstanceFreesQuota() {
        Tenant tenant = newTenant(PlanTier.FREE);
        Deployment first = deploy(tenant, "a", InstanceType.COMPUTE, true);
        deploy(tenant, "b", InstanceType.STORAGE, true);
        deploy(tenant, "c", InstanceType.QUEUE, true);
        instanceService.terminate(first.getInstance().getId());
        Deployment replacement = deploy(tenant, "d", InstanceType.CACHE, true);
        assertEquals(InstanceState.RUNNING, replacement.getInstance().getState());
    }

    @Test
    void legalLifecycleTransitions() {
        Tenant tenant = newTenant(PlanTier.PRO);
        Deployment deployment = deploy(tenant, "web", InstanceType.COMPUTE, true);
        Long id = deployment.getInstance().getId();
        assertEquals(InstanceState.RUNNING, instanceService.get(id).getState());
        assertEquals(InstanceState.STOPPED, instanceService.stop(id).getState());
        assertEquals(InstanceState.RUNNING, instanceService.start(id).getState());
        assertEquals(InstanceState.TERMINATED, instanceService.terminate(id).getState());
    }

    @Test
    void illegalLifecycleTransitionsAreRejected() {
        Tenant tenant = newTenant(PlanTier.PRO);
        Deployment deployment = deploy(tenant, "web", InstanceType.COMPUTE, true);
        Long id = deployment.getInstance().getId();
        assertThrows(ConflictException.class, () -> instanceService.start(id));
        instanceService.stop(id);
        assertThrows(ConflictException.class, () -> instanceService.stop(id));
        instanceService.terminate(id);
        assertThrows(ConflictException.class, () -> instanceService.start(id));
        assertThrows(ConflictException.class, () -> instanceService.stop(id));
        assertThrows(ConflictException.class, () -> instanceService.terminate(id));
    }

    @Test
    void provisioningInstanceCannotBeStartedDirectlyButDeploymentCompletesIt() {
        Tenant tenant = newTenant(PlanTier.PRO);
        Deployment deployment = deploy(tenant, "async", InstanceType.COMPUTE, false);
        Long instanceId = deployment.getInstance().getId();
        assertEquals(InstanceState.PROVISIONING, instanceService.get(instanceId).getState());
        assertThrows(ConflictException.class, () -> instanceService.start(instanceId));
        assertThrows(ConflictException.class, () -> instanceService.stop(instanceId));
        deploymentService.complete(deployment.getId());
        assertEquals(InstanceState.RUNNING, instanceService.get(instanceId).getState());
        assertThrows(ConflictException.class, () -> deploymentService.complete(deployment.getId()));
    }

    @Test
    void failedDeploymentTerminatesInstanceAndFreesQuota() {
        Tenant tenant = newTenant(PlanTier.FREE);
        Deployment deployment = deploy(tenant, "bad", InstanceType.COMPUTE, false);
        deploymentService.fail(deployment.getId(), "image pull error");
        ServiceInstance instance = instanceService.get(deployment.getInstance().getId());
        assertEquals(InstanceState.TERMINATED, instance.getState());
        assertEquals(0, quotaService.usage(tenant).totalUsed());
    }

    @Test
    void suspendedTenantCannotDeploy() {
        Tenant tenant = newTenant(PlanTier.PRO);
        tenantService.update(tenant.getId(),
                new com.eln.cloudplatform.dto.TenantDtos.TenantUpdateRequest(
                        null, com.eln.cloudplatform.model.TenantStatus.SUSPENDED));
        assertThrows(ConflictException.class,
                () -> deploy(tenant, "x", InstanceType.COMPUTE, true));
    }
}
