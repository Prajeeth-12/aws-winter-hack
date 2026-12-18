package com.blanketrun.inventory.mapper;

import com.blanketrun.inventory.dto.InventoryEventResponse;
import com.blanketrun.inventory.dto.InventoryStockResponse;
import com.blanketrun.inventory.dto.ItemCategoryResponse;
import com.blanketrun.inventory.entity.InventoryEvent;
import com.blanketrun.inventory.entity.InventoryStock;
import com.blanketrun.inventory.entity.ItemCategory;
import org.springframework.stereotype.Component;

@Component
public class InventoryMapper {

    public ItemCategoryResponse toCategoryResponse(ItemCategory category) {
        return new ItemCategoryResponse(
                category.getId(),
                category.getCode(),
                category.getName(),
                category.getUnit(),
                category.getDescription(),
                category.isActive()
        );
    }

    public InventoryStockResponse toStockResponse(InventoryStock stock) {
        return new InventoryStockResponse(
                stock.getId(),
                stock.getCollectionPoint().getId(),
                stock.getCollectionPoint().getName(),
                stock.getCategory().getId(),
                stock.getCategory().getCode(),
                stock.getCategory().getName(),
                stock.getCondition(),
                stock.getTotalQuantity(),
                stock.getReservedQuantity(),
                stock.getAvailableQuantity(),
                stock.isAllocatable(),
                stock.getUpdatedAt()
        );
    }

    public InventoryEventResponse toEventResponse(InventoryEvent event) {
        return new InventoryEventResponse(
                event.getId(),
                event.getInventoryStock().getId(),
                event.getEventType(),
                event.getQuantityDelta(),
                event.getResultingTotal(),
                event.getResultingReserved(),
                event.getResultingAvailable(),
                event.getReferenceType(),
                event.getReferenceId(),
                event.getPerformedBy().getId(),
                event.getPerformedBy().getFullName(),
                event.getNotes(),
                event.getCreatedAt()
        );
    }
}
