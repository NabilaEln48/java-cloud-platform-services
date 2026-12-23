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

@Entity
@Table(name = "service_instances")
public class ServiceInstance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "region_id", nullable = false)
    private Region region;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InstanceType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SizeTier sizeTier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InstanceState state = InstanceState.PROVISIONING;

    @Column(nullable = false, length = 50)
    private String version;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    protected ServiceInstance() {
    }

    public ServiceInstance(String name, Tenant tenant, Region region,
                           InstanceType type, SizeTier sizeTier, String version) {
        this.name = name;
        this.tenant = tenant;
        this.region = region;
        this.type = type;
        this.sizeTier = sizeTier;
        this.version = version;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Tenant getTenant() { return tenant; }
    public Region getRegion() { return region; }
    public InstanceType getType() { return type; }
    public SizeTier getSizeTier() { return sizeTier; }
    public InstanceState getState() { return state; }
    public String getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setState(InstanceState state) {
        this.state = state;
        this.updatedAt = Instant.now();
    }
}
