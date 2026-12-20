package com.blanketrun.inventory.service;

import com.blanketrun.collection.entity.CollectionPoint;
import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.inventory.dto.InventoryEventResponse;
import com.blanketrun.inventory.dto.InventoryStockResponse;
import com.blanketrun.inventory.dto.MarkDamagedRequest;
import com.blanketrun.inventory.entity.InventoryStock;
import com.blanketrun.inventory.entity.ItemCategory;
import com.blanketrun.inventory.entity.ItemCondition;
import com.blanketrun.user.entity.User;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface InventoryService {
    void recordDonationStock(
            CollectionPoint collectionPoint,
            ItemCategory category,
            ItemCondition condition,
            int quantity,
            UUID donationId,
            User performedBy,
            String notes
    );

    InventoryStockResponse markDamaged(UUID stockId, MarkDamagedRequest request, String actorEmail);

    InventoryStock reserveStock(UUID stockId, int quantity, UUID allocationId, User actor);

    InventoryStock releaseStock(UUID stockId, int quantity, UUID allocationId, User actor);

    InventoryStock dispatchStock(UUID stockId, int quantity, UUID allocationId, User actor);

    InventoryStock returnStock(UUID stockId, int quantity, UUID allocationId, User actor, String notes);

    PageResponse<InventoryStockResponse> search(
            UUID collectionPointId,
            UUID categoryId,
            ItemCondition condition,
            boolean allocatableOnly,
            Pageable pageable
    );

    PageResponse<InventoryEventResponse> listEvents(UUID stockId, String actorEmail, Pageable pageable);
}
