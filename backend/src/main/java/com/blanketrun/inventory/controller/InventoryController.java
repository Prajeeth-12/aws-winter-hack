package com.blanketrun.inventory.controller;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.inventory.dto.InventoryEventResponse;
import com.blanketrun.inventory.dto.InventoryStockResponse;
import com.blanketrun.inventory.dto.MarkDamagedRequest;
import com.blanketrun.inventory.entity.ItemCondition;
import com.blanketrun.inventory.service.InventoryService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLECTION_MANAGER', 'SHELTER_MANAGER')")
    public PageResponse<InventoryStockResponse> search(
            @RequestParam(required = false) UUID collectionPointId,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) ItemCondition condition,
            @RequestParam(defaultValue = "false") boolean allocatableOnly,
            @PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return inventoryService.search(collectionPointId, categoryId, condition, allocatableOnly, pageable);
    }

    @GetMapping("/{stockId}/events")
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLECTION_MANAGER')")
    public PageResponse<InventoryEventResponse> listEvents(
            @PathVariable UUID stockId,
            @PageableDefault(size = 20) Pageable pageable,
            Authentication authentication
    ) {
        return inventoryService.listEvents(stockId, authentication.getName(), pageable);
    }

    @PostMapping("/{stockId}/mark-damaged")
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLECTION_MANAGER')")
    public InventoryStockResponse markDamaged(
            @PathVariable UUID stockId,
            @Valid @RequestBody MarkDamagedRequest request,
            Authentication authentication
    ) {
        return inventoryService.markDamaged(stockId, request, authentication.getName());
    }
}
