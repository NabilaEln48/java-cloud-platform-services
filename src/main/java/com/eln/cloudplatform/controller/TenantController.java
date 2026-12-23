package com.eln.cloudplatform.controller;

import com.eln.cloudplatform.dto.TenantDtos.QuotaResponse;
import com.eln.cloudplatform.dto.TenantDtos.TenantRequest;
import com.eln.cloudplatform.dto.TenantDtos.TenantResponse;
import com.eln.cloudplatform.dto.TenantDtos.TenantUpdateRequest;
import com.eln.cloudplatform.dto.UsageDtos.CostEstimate;
import com.eln.cloudplatform.dto.UsageDtos.MonthlyUsageSummary;
import com.eln.cloudplatform.service.CostService;
import com.eln.cloudplatform.service.QuotaService;
import com.eln.cloudplatform.service.TenantService;
import com.eln.cloudplatform.service.UsageService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private final TenantService tenantService;
    private final QuotaService quotaService;
    private final UsageService usageService;
    private final CostService costService;

    public TenantController(TenantService tenantService, QuotaService quotaService,
                            UsageService usageService, CostService costService) {
        this.tenantService = tenantService;
        this.quotaService = quotaService;
        this.usageService = usageService;
        this.costService = costService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantResponse create(@Valid @RequestBody TenantRequest request) {
        return TenantResponse.from(tenantService.create(request));
    }

    @GetMapping
    public Page<TenantResponse> list(Pageable pageable) {
        return tenantService.list(pageable).map(TenantResponse::from);
    }

    @GetMapping("/{id}")
    public TenantResponse get(@PathVariable Long id) {
        return TenantResponse.from(tenantService.get(id));
    }

    @PatchMapping("/{id}")
    public TenantResponse update(@PathVariable Long id,
                                 @Valid @RequestBody TenantUpdateRequest request) {
        return TenantResponse.from(tenantService.update(id, request));
    }

    @GetMapping("/{id}/quota")
    public QuotaResponse quota(@PathVariable Long id) {
        return quotaService.usage(tenantService.get(id));
    }

    @GetMapping("/{id}/usage")
    public MonthlyUsageSummary usage(@PathVariable Long id,
                                     @RequestParam(required = false) String month) {
        return usageService.monthlySummary(id, parseMonth(month));
    }

    @GetMapping("/{id}/cost-estimate")
    public CostEstimate costEstimate(@PathVariable Long id,
                                     @RequestParam(required = false) String month) {
        return costService.estimate(id, parseMonth(month));
    }

    static YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) {
            return YearMonth.now(java.time.ZoneOffset.UTC);
        }
        try {
            return YearMonth.parse(month);
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("month must be formatted YYYY-MM: " + month);
        }
    }
}
