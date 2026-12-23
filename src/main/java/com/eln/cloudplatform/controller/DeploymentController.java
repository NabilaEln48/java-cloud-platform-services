package com.eln.cloudplatform.controller;

import com.eln.cloudplatform.dto.DeploymentDtos.DeploymentRequest;
import com.eln.cloudplatform.dto.DeploymentDtos.DeploymentResponse;
import com.eln.cloudplatform.dto.DeploymentDtos.FailRequest;
import com.eln.cloudplatform.model.DeploymentStatus;
import com.eln.cloudplatform.service.DeploymentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/deployments")
public class DeploymentController {

    private final DeploymentService deploymentService;

    public DeploymentController(DeploymentService deploymentService) {
        this.deploymentService = deploymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DeploymentResponse create(@Valid @RequestBody DeploymentRequest request) {
        return DeploymentResponse.from(deploymentService.create(request));
    }

    @GetMapping
    public Page<DeploymentResponse> list(@RequestParam(required = false) Long tenantId,
                                         @RequestParam(required = false) DeploymentStatus status,
                                         Pageable pageable) {
        return deploymentService.search(tenantId, status, pageable)
                .map(DeploymentResponse::from);
    }

    @GetMapping("/{id}")
    public DeploymentResponse get(@PathVariable Long id) {
        return DeploymentResponse.from(deploymentService.get(id));
    }

    @PostMapping("/{id}/complete")
    public DeploymentResponse complete(@PathVariable Long id) {
        return DeploymentResponse.from(deploymentService.complete(id));
    }

    @PostMapping("/{id}/fail")
    public DeploymentResponse fail(@PathVariable Long id,
                                   @RequestBody(required = false) FailRequest request) {
        String reason = request != null ? request.reason() : null;
        return DeploymentResponse.from(deploymentService.fail(id, reason));
    }
}
