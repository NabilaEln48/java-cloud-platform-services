package com.eln.cloudplatform.controller;

import com.eln.cloudplatform.dto.RegionDtos.RegionRequest;
import com.eln.cloudplatform.dto.RegionDtos.RegionResponse;
import com.eln.cloudplatform.model.Region;
import com.eln.cloudplatform.service.RegionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/regions")
public class RegionController {

    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RegionResponse create(@Valid @RequestBody RegionRequest request) {
        Region region = regionService.create(request);
        return RegionResponse.from(region, 0);
    }

    @GetMapping
    public List<RegionResponse> list() {
        return regionService.list().stream()
                .map(r -> RegionResponse.from(r, regionService.usedUnits(r.getId())))
                .toList();
    }

    @GetMapping("/{code}")
    public RegionResponse get(@PathVariable String code) {
        Region region = regionService.getByCode(code);
        return RegionResponse.from(region, regionService.usedUnits(region.getId()));
    }
}
