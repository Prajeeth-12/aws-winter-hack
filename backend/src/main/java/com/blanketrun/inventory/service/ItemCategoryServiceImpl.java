package com.blanketrun.inventory.service;

import com.blanketrun.common.exception.ConflictException;
import com.blanketrun.inventory.dto.CreateItemCategoryRequest;
import com.blanketrun.inventory.dto.ItemCategoryResponse;
import com.blanketrun.inventory.entity.ItemCategory;
import com.blanketrun.inventory.mapper.InventoryMapper;
import com.blanketrun.inventory.repository.ItemCategoryRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemCategoryServiceImpl implements ItemCategoryService {

    private final ItemCategoryRepository categoryRepository;
    private final InventoryMapper mapper;

    public ItemCategoryServiceImpl(ItemCategoryRepository categoryRepository, InventoryMapper mapper) {
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemCategoryResponse> listActive() {
        return categoryRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(mapper::toCategoryResponse)
                .toList();
    }

    @Override
    @Transactional
    public ItemCategoryResponse create(CreateItemCategoryRequest request) {
        String normalizedCode = request.code().trim().toUpperCase(Locale.ROOT);
        if (categoryRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("Item category code already exists");
        }

        ItemCategory category = new ItemCategory();
        category.setCode(normalizedCode);
        category.setName(request.name().trim());
        category.setUnit(request.unit().trim().toUpperCase(Locale.ROOT));
        category.setDescription(request.description() != null ? request.description().trim() : null);
        category.setActive(true);

        return mapper.toCategoryResponse(categoryRepository.save(category));
    }
}
