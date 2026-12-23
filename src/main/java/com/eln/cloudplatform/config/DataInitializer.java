package com.eln.cloudplatform.config;

import com.eln.cloudplatform.model.Deployment;
import com.eln.cloudplatform.model.DeploymentStatus;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.PlanTier;
import com.eln.cloudplatform.model.Region;
import com.eln.cloudplatform.model.ServiceInstance;
import com.eln.cloudplatform.model.SizeTier;
import com.eln.cloudplatform.model.Tenant;
import com.eln.cloudplatform.model.UsageEvent;
import com.eln.cloudplatform.model.UsageMetric;
import com.eln.cloudplatform.repository.DeploymentRepository;
import com.eln.cloudplatform.repository.RegionRepository;
import com.eln.cloudplatform.repository.ServiceInstanceRepository;
import com.eln.cloudplatform.repository.TenantRepository;
import com.eln.cloudplatform.repository.UsageEventRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Seeds regions plus a demo tenant with two running instances and a few
 * usage events, so every endpoint returns meaningful data on first run.
 * Idempotent: does nothing when regions already exist.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final RegionRepository regions;
    private final TenantRepository tenants;
    private final ServiceInstanceRepository instances;
    private final DeploymentRepository deployments;
    private final UsageEventRepository usage;

    public DataInitializer(RegionRepository regions, TenantRepository tenants,
                           ServiceInstanceRepository instances,
                           DeploymentRepository deployments,
                           UsageEventRepository usage) {
        this.regions = regions;
        this.tenants = tenants;
        this.instances = instances;
        this.deployments = deployments;
        this.usage = usage;
    }

    @Override
    public void run(String... args) {
        if (regions.count() > 0) {
            return;
        }
        Region montreal = regions.save(new Region("ca-central-1", "Canada (Montreal)", 500));
        regions.save(new Region("ca-west-1", "Canada (Calgary)", 300));
        Region virginia = regions.save(new Region("us-east-1", "US East (N. Virginia)", 1000));
        regions.save(new Region("eu-west-1", "Europe (Ireland)", 600));

        Tenant demo = tenants.save(new Tenant("demo-tenant", PlanTier.PRO));
        seedInstance(demo, montreal, "demo-api", InstanceType.COMPUTE, SizeTier.MEDIUM, "1.4.0");
        ServiceInstance db = seedInstance(demo, virginia, "demo-db",
                InstanceType.DATABASE, SizeTier.SMALL, "15.2");

        usage.save(new UsageEvent(db, UsageMetric.STORAGE_GB, 42.5, Instant.now()));
        usage.save(new UsageEvent(db, UsageMetric.CPU_HOURS, 18.0, Instant.now()));
    }

    private ServiceInstance seedInstance(Tenant tenant, Region region, String name,
                                         InstanceType type, SizeTier size, String version) {
        ServiceInstance instance = new ServiceInstance(name, tenant, region, type, size, version);
        instance.setState(InstanceState.RUNNING);
        instance = instances.save(instance);
        Deployment deployment = new Deployment(tenant, instance, version);
        deployment.setStatus(DeploymentStatus.SUCCEEDED);
        deployment.setStartedAt(Instant.now());
        deployment.setCompletedAt(Instant.now());
        deployment.addStep("seeded demo deployment");
        deployment.addStep("deployment succeeded");
        deployments.save(deployment);
        return instance;
    }
}
