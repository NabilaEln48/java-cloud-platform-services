package com.eln.cloudplatform.model;

/**
 * Subscription plan with its instance quotas. Quotas count every
 * non-terminated instance: a tenant-wide ceiling plus a per-type ceiling
 * so one service type cannot consume the whole plan.
 */
public enum PlanTier {
    FREE(3, 2),
    PRO(20, 10),
    ENTERPRISE(100, 50);

    private final int maxInstances;
    private final int maxInstancesPerType;

    PlanTier(int maxInstances, int maxInstancesPerType) {
        this.maxInstances = maxInstances;
        this.maxInstancesPerType = maxInstancesPerType;
    }

    public int getMaxInstances() {
        return maxInstances;
    }

    public int getMaxInstancesPerType() {
        return maxInstancesPerType;
    }
}
