package com.eln.cloudplatform.dto;

import com.eln.cloudplatform.model.Deployment;
import com.eln.cloudplatform.model.DeploymentStatus;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.model.SizeTier;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class DeploymentDtos {
    private DeploymentDtos() {
    }

    /**
     * autoComplete defaults to true: provisioning runs synchronously and
     * deterministically to SUCCEEDED. Set it to false to leave the
     * deployment RUNNING and finish it via the complete/fail endpoints,
     * which models an asynchronous provisioner.
     */
    public record DeploymentRequest(
            @NotNull Long tenantId,
            @NotBlank String regionCode,
            @NotBlank @Size(max = 100) String instanceName,
            @NotNull InstanceType type,
            @NotNull SizeTier sizeTier,
            @NotBlank @Size(max = 50) String version,
            Boolean autoComplete) {
        public boolean autoCompleteOrDefault() {
            return autoComplete == null || autoComplete;
        }
    }

    public record FailRequest(@Size(max = 500) String reason) {
    }

    public record DeploymentResponse(Long id, Long tenantId, Long instanceId, String instanceName,
                                     String version, DeploymentStatus status, List<String> steps,
                                     String failureReason, Instant createdAt,
                                     Instant startedAt, Instant completedAt) {
        public static DeploymentResponse from(Deployment d) {
            return new DeploymentResponse(d.getId(), d.getTenant().getId(),
                    d.getInstance().getId(), d.getInstance().getName(), d.getVersion(),
                    d.getStatus(), List.copyOf(d.getSteps()), d.getFailureReason(),
                    d.getCreatedAt(), d.getStartedAt(), d.getCompletedAt());
        }
    }
}
