package com.blanketrun.allocation.controller;

import com.blanketrun.allocation.dto.AllocationResponse;
import com.blanketrun.allocation.dto.AutoAllocationResponse;
import com.blanketrun.allocation.dto.ManualAllocationRequest;
import com.blanketrun.allocation.entity.AllocationStatus;
import com.blanketrun.allocation.service.AllocationService;
import com.blanketrun.common.dto.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/allocations")
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @PostMapping("/requests/{requestId}/auto-allocate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AutoAllocationResponse> autoAllocate(
            @PathVariable UUID requestId,
            @RequestParam(defaultValue = "50.0") double maxDistanceKm,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(allocationService.autoAllocate(requestId, maxDistanceKm, authentication.getName()));
    }

    @PostMapping("/manual")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AllocationResponse> manualAllocate(
            @Valid @RequestBody ManualAllocationRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(allocationService.manualAllocate(request, authentication.getName()));
    }

    @PostMapping("/{allocationId}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public AllocationResponse cancel(@PathVariable UUID allocationId, Authentication authentication) {
        return allocationService.cancelAllocation(allocationId, authentication.getName());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLECTION_MANAGER', 'SHELTER_MANAGER')")
    public PageResponse<AllocationResponse> list(
            @RequestParam(required = false) UUID shelterRequestId,
            @RequestParam(required = false) UUID collectionPointId,
            @RequestParam(required = false) AllocationStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return allocationService.list(shelterRequestId, collectionPointId, status, pageable);
    }
}
