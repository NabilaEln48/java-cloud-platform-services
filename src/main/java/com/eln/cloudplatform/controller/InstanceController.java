package com.eln.cloudplatform.controller;

import com.eln.cloudplatform.dto.InstanceDtos.InstanceResponse;
import com.eln.cloudplatform.model.InstanceState;
import com.eln.cloudplatform.model.InstanceType;
import com.eln.cloudplatform.service.InstanceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/instances")
public class InstanceController {

    private final InstanceService instanceService;

    public InstanceController(InstanceService instanceService) {
        this.instanceService = instanceService;
    }

    @GetMapping
    public Page<InstanceResponse> list(@RequestParam(required = false) Long tenantId,
                                       @RequestParam(required = false) InstanceState state,
                                       @RequestParam(required = false) InstanceType type,
                                       @RequestParam(required = false) String regionCode,
                                       Pageable pageable) {
        return instanceService.search(tenantId, state, type, regionCode, pageable)
                .map(InstanceResponse::from);
    }

    @GetMapping("/{id}")
    public InstanceResponse get(@PathVariable Long id) {
        return InstanceResponse.from(instanceService.get(id));
    }

    @PostMapping("/{id}/start")
    public InstanceResponse start(@PathVariable Long id) {
        return InstanceResponse.from(instanceService.start(id));
    }

    @PostMapping("/{id}/stop")
    public InstanceResponse stop(@PathVariable Long id) {
        return InstanceResponse.from(instanceService.stop(id));
    }

    @PostMapping("/{id}/terminate")
    public InstanceResponse terminate(@PathVariable Long id) {
        return InstanceResponse.from(instanceService.terminate(id));
    }
}
