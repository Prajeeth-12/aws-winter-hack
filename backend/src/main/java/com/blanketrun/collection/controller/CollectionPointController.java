package com.blanketrun.collection.controller;

import com.blanketrun.collection.dto.AssignManagerRequest;
import com.blanketrun.collection.dto.CollectionPointResponse;
import com.blanketrun.collection.dto.CreateCollectionPointRequest;
import com.blanketrun.collection.dto.UpdateCollectionPointStatusRequest;
import com.blanketrun.collection.service.CollectionPointService;
import com.blanketrun.common.dto.PageResponse;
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
@RequestMapping("/api/v1/collection-points")
public class CollectionPointController {

    private final CollectionPointService collectionPointService;

    public CollectionPointController(CollectionPointService collectionPointService) {
        this.collectionPointService = collectionPointService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CollectionPointResponse> create(@Valid @RequestBody CreateCollectionPointRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(collectionPointService.create(request));
    }

    @GetMapping
    public PageResponse<CollectionPointResponse> list(
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @RequestParam(required = false) String city,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return collectionPointService.list(activeOnly, city, pageable);
    }

    @GetMapping("/{id}")
    public CollectionPointResponse getById(@PathVariable UUID id) {
        return collectionPointService.getById(id);
    }

    @PatchMapping("/{id}/manager")
    @PreAuthorize("hasRole('ADMIN')")
    public CollectionPointResponse assignManager(
            @PathVariable UUID id,
            @Valid @RequestBody AssignManagerRequest request
    ) {
        return collectionPointService.assignManager(id, request.managerId());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public CollectionPointResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCollectionPointStatusRequest request
    ) {
        return collectionPointService.updateStatus(id, request.active());
    }
}
