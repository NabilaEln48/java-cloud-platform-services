package com.eln.cloudplatform.controller;

import com.eln.cloudplatform.dto.UsageDtos.UsageRequest;
import com.eln.cloudplatform.dto.UsageDtos.UsageResponse;
import com.eln.cloudplatform.model.UsageMetric;
import com.eln.cloudplatform.service.UsageService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usage")
public class UsageController {

    private final UsageService usageService;

    public UsageController(UsageService usageService) {
        this.usageService = usageService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsageResponse record(@Valid @RequestBody UsageRequest request) {
        return UsageResponse.from(usageService.record(request));
    }

    @GetMapping
    public Page<UsageResponse> list(@RequestParam(required = false) Long instanceId,
                                    @RequestParam(required = false) Long tenantId,
                                    @RequestParam(required = false) UsageMetric metric,
                                    Pageable pageable) {
        return usageService.search(instanceId, tenantId, metric, pageable)
                .map(UsageResponse::from);
    }
}
