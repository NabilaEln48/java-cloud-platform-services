package com.eln.cloudplatform.model;

import java.util.EnumSet;
import java.util.Set;

/**
 * Service instance lifecycle:
 *   PROVISIONING -> RUNNING -> STOPPED -> RUNNING ... -> TERMINATED
 * PROVISIONING may also be cancelled straight to TERMINATED (for example
 * when its deployment fails). TERMINATED is final.
 */
public enum InstanceState {
    PROVISIONING,
    RUNNING,
    STOPPED,
    TERMINATED;

    private static final java.util.Map<InstanceState, Set<InstanceState>> ALLOWED = java.util.Map.of(
            PROVISIONING, EnumSet.of(RUNNING, TERMINATED),
            RUNNING, EnumSet.of(STOPPED, TERMINATED),
            STOPPED, EnumSet.of(RUNNING, TERMINATED),
            TERMINATED, EnumSet.noneOf(InstanceState.class)
    );

    public boolean canTransitionTo(InstanceState target) {
        return ALLOWED.get(this).contains(target);
    }
}
