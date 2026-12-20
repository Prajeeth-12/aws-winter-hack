package com.blanketrun.request.controller;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.request.dto.CreateShelterRequestDto;
import com.blanketrun.request.dto.ShelterRequestResponse;
import com.blanketrun.request.dto.UpdateShelterRequestDto;
import com.blanketrun.request.entity.RequestPriority;
import com.blanketrun.request.entity.RequestStatus;
import com.blanketrun.request.service.ShelterRequestService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shelter-requests")
public class ShelterRequestController {

    private final ShelterRequestService shelterRequestService;

    public ShelterRequestController(ShelterRequestService shelterRequestService) {
        this.shelterRequestService = shelterRequestService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SHELTER_MANAGER')")
    public ResponseEntity<ShelterRequestResponse> create(
            @Valid @RequestBody CreateShelterRequestDto request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shelterRequestService.create(request, authentication.getName()));
    }

    @GetMapping
    public PageResponse<ShelterRequestResponse> list(
            @RequestParam(required = false) UUID shelterId,
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) RequestPriority priority,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return shelterRequestService.list(shelterId, status, priority, pageable);
    }

    @GetMapping("/{id}")
    public ShelterRequestResponse getById(@PathVariable UUID id) {
        return shelterRequestService.getById(id);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SHELTER_MANAGER')")
    public ShelterRequestResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateShelterRequestDto request,
            Authentication authentication
    ) {
        return shelterRequestService.update(id, request, authentication.getName());
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'SHELTER_MANAGER')")
    public ShelterRequestResponse cancel(@PathVariable UUID id, Authentication authentication) {
        return shelterRequestService.cancel(id, authentication.getName());
    }
}
