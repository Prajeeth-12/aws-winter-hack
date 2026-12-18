package com.blanketrun.shelter.controller;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.shelter.dto.AssignShelterManagerRequest;
import com.blanketrun.shelter.dto.CreateShelterRequest;
import com.blanketrun.shelter.dto.ShelterResponse;
import com.blanketrun.shelter.dto.UpdateShelterStatusRequest;
import com.blanketrun.shelter.service.ShelterService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shelters")
public class ShelterController {

    private final ShelterService shelterService;

    public ShelterController(ShelterService shelterService) {
        this.shelterService = shelterService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ShelterResponse> create(@Valid @RequestBody CreateShelterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shelterService.create(request));
    }

    @GetMapping
    public PageResponse<ShelterResponse> list(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @RequestParam(required = false) String city,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return shelterService.list(activeOnly, city, pageable);
    }

    @GetMapping("/{id}")
    public ShelterResponse getById(@PathVariable UUID id) {
        return shelterService.getById(id);
    }

    @PatchMapping("/{id}/manager")
    @PreAuthorize("hasRole('ADMIN')")
    public ShelterResponse assignManager(
            @PathVariable UUID id,
            @Valid @RequestBody AssignShelterManagerRequest request
    ) {
        return shelterService.assignManager(id, request.managerId());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ShelterResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateShelterStatusRequest request
    ) {
        return shelterService.updateStatus(id, request.active());
    }
}
