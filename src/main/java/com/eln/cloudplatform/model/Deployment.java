package com.eln.cloudplatform.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * One provisioning request. Creating a deployment creates its service
 * instance in PROVISIONING; completing the deployment moves the instance
 * to RUNNING, failing it terminates the instance and frees quota/capacity.
 * The ordered provisioning steps are recorded for auditability.
 */
@Entity
@Table(name = "deployments")
public class Deployment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "instance_id", nullable = false, unique = true)
    private ServiceInstance instance;

    @Column(nullable = false, length = 50)
    private String version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeploymentStatus status = DeploymentStatus.PENDING;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "deployment_steps", joinColumns = @JoinColumn(name = "deployment_id"))
    @Column(name = "step", length = 200)
    private List<String> steps = new ArrayList<>();

    @Column(length = 500)
    private String failureReason;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    private Instant startedAt;
    private Instant completedAt;

    protected Deployment() {
    }

    public Deployment(Tenant tenant, ServiceInstance instance, String version) {
        this.tenant = tenant;
        this.instance = instance;
        this.version = version;
    }

    public void addStep(String step) {
        steps.add(step);
    }

    public Long getId() { return id; }
    public Tenant getTenant() { return tenant; }
    public ServiceInstance getInstance() { return instance; }
    public String getVersion() { return version; }
    public DeploymentStatus getStatus() { return status; }
    public void setStatus(DeploymentStatus status) { this.status = status; }
    public List<String> getSteps() { return steps; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
