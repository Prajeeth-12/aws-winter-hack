package com.blanketrun.inventory.controller;

import com.blanketrun.inventory.dto.CreateItemCategoryRequest;
import com.blanketrun.inventory.dto.ItemCategoryResponse;
import com.blanketrun.inventory.service.ItemCategoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/item-categories")
public class ItemCategoryController {

    private final ItemCategoryService itemCategoryService;

    public ItemCategoryController(ItemCategoryService itemCategoryService) {
        this.itemCategoryService = itemCategoryService;
    }

    @GetMapping
    public List<ItemCategoryResponse> listActive() {
        return itemCategoryService.listActive();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ItemCategoryResponse> create(@Valid @RequestBody CreateItemCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(itemCategoryService.create(request));
    }
}
