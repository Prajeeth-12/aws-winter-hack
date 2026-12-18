package com.blanketrun.inventory.service;

import com.blanketrun.inventory.dto.CreateItemCategoryRequest;
import com.blanketrun.inventory.dto.ItemCategoryResponse;
import java.util.List;

public interface ItemCategoryService {
    List<ItemCategoryResponse> listActive();

    ItemCategoryResponse create(CreateItemCategoryRequest request);
}
