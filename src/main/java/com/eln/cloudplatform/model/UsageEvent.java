package com.eln.cloudplatform.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One metered usage record for an instance. The tenant is denormalised
 * onto the event so monthly tenant summaries are a single indexed query.
 */
@Entity
@Table(name = "usage_events")
public class UsageEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "instance_id", nullable = false)
    private ServiceInstance instance;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UsageMetric metric;

    @Column(nullable = false)
    private double quantity;

    @Column(nullable = false)
    private Instant recordedAt;

    protected UsageEvent() {
    }

    public UsageEvent(ServiceInstance instance, UsageMetric metric, double quantity, Instant recordedAt) {
        this.instance = instance;
        this.tenant = instance.getTenant();
        this.metric = metric;
        this.quantity = quantity;
        this.recordedAt = recordedAt;
    }

    public Long getId() { return id; }
    public ServiceInstance getInstance() { return instance; }
    public Tenant getTenant() { return tenant; }
    public UsageMetric getMetric() { return metric; }
    public double getQuantity() { return quantity; }
    public Instant getRecordedAt() { return recordedAt; }
}
