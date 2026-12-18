package com.blanketrun.matching.repository;

import com.blanketrun.collection.entity.CollectionPoint;
import com.blanketrun.collection.repository.CollectionPointRepository;
import com.blanketrun.common.exception.ResourceNotFoundException;
import com.blanketrun.inventory.entity.InventoryStock;
import com.blanketrun.inventory.entity.ItemCondition;
import com.blanketrun.inventory.repository.InventoryStockRepository;
import com.blanketrun.shelter.entity.Shelter;
import com.blanketrun.shelter.repository.ShelterRepository;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@Profile("test")
public class H2MatchingRepository implements MatchingRepository {

    private static final double EARTH_RADIUS_KM = 6371.0088;

    private final InventoryStockRepository stockRepository;
    private final CollectionPointRepository collectionPointRepository;
    private final ShelterRepository shelterRepository;

    public H2MatchingRepository(
            InventoryStockRepository stockRepository,
            CollectionPointRepository collectionPointRepository,
            ShelterRepository shelterRepository
    ) {
        this.stockRepository = stockRepository;
        this.collectionPointRepository = collectionPointRepository;
        this.shelterRepository = shelterRepository;
    }

    @Override
    public List<CandidateRow> findNearbyAllocatableStocks(UUID shelterId, UUID categoryId, double maxDistanceKm) {
        Shelter shelter = shelterRepository.findById(shelterId)
                .orElseThrow(() -> new ResourceNotFoundException("Shelter not found"));

        List<InventoryStock> stocks = stockRepository
                .search(null, categoryId, null, true, Pageable.unpaged())
                .getContent();

        return stocks.stream()
                .filter(s -> s.getCollectionPoint().isActive())
                .map(s -> {
                    CollectionPoint cp = s.getCollectionPoint();
                    double dist = haversineKm(cp.getLatitude(), cp.getLongitude(), shelter.getLatitude(), shelter.getLongitude());
                    return new CandidateRow(
                            s.getId(),
                            cp.getId(),
                            cp.getName(),
                            cp.getCity(),
                            s.getCondition(),
                            s.getAvailableQuantity(),
                            Math.round(dist * 1000.0) / 1000.0
                    );
                })
                .filter(c -> c.distanceKm() <= maxDistanceKm)
                .sorted(Comparator
                        .comparingDouble(CandidateRow::distanceKm)
                        .thenComparingInt(c -> c.condition() == ItemCondition.GOOD ? 0 : 1)
                        .thenComparing(Comparator.comparingInt(CandidateRow::availableQuantity).reversed()))
                .toList();
    }

    @Override
    public double computeDistanceKm(UUID collectionPointId, UUID shelterId) {
        CollectionPoint cp = collectionPointRepository.findById(collectionPointId)
                .orElseThrow(() -> new ResourceNotFoundException("Collection point not found"));
        Shelter shelter = shelterRepository.findById(shelterId)
                .orElseThrow(() -> new ResourceNotFoundException("Shelter not found"));
        double dist = haversineKm(cp.getLatitude(), cp.getLongitude(), shelter.getLatitude(), shelter.getLongitude());
        return Math.round(dist * 1000.0) / 1000.0;
    }

    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
