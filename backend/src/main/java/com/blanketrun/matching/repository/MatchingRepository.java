package com.blanketrun.matching.repository;

import com.blanketrun.inventory.entity.ItemCondition;
import java.util.List;
import java.util.UUID;

public interface MatchingRepository {

    record CandidateRow(
            UUID inventoryStockId,
            UUID collectionPointId,
            String collectionPointName,
            String city,
            ItemCondition condition,
            int availableQuantity,
            double distanceKm
    ) {
    }

    List<CandidateRow> findNearbyAllocatableStocks(UUID shelterId, UUID categoryId, double maxDistanceKm);

    double computeDistanceKm(UUID collectionPointId, UUID shelterId);
}
