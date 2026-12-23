package com.eln.cloudplatform.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A deployment region. Capacity is expressed in abstract capacity units;
 * each instance size tier consumes a fixed number of units while it is
 * not terminated.
 */
@Entity
@Table(name = "regions")
public class Region {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int capacityUnits;

    @Column(nullable = false)
    private boolean active = true;

    protected Region() {
    }

    public Region(String code, String name, int capacityUnits) {
        this.code = code;
        this.name = name;
        this.capacityUnits = capacityUnits;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public int getCapacityUnits() { return capacityUnits; }
    public void setCapacityUnits(int capacityUnits) { this.capacityUnits = capacityUnits; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
