package com.blanketrun.matching.dto;

import com.blanketrun.inventory.entity.ItemCondition;
import java.util.UUID;

public record MatchingCandidateResponse(
        UUID inventoryStockId,
        UUID collectionPointId,
        String collectionPointName,
        String city,
        ItemCondition condition,
        int availableQuantity,
        double distanceKm,
        int suggestedQuantity
) {
}
