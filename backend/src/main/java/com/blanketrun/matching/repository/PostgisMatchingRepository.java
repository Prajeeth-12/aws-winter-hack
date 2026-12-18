package com.blanketrun.matching.repository;

import com.blanketrun.inventory.entity.ItemCondition;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("!test")
public class PostgisMatchingRepository implements MatchingRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @SuppressWarnings("unchecked")
    public List<CandidateRow> findNearbyAllocatableStocks(UUID shelterId, UUID categoryId, double maxDistanceKm) {
        String sql = """
                SELECT
                    st.id AS inventory_stock_id,
                    cp.id AS collection_point_id,
                    cp.name AS collection_point_name,
                    cp.city AS city,
                    st.condition AS condition,
                    st.available_quantity AS available_quantity,
                    ROUND((ST_Distance(cp.location, s.location) / 1000.0)::numeric, 3)::double precision AS distance_km
                FROM inventory_stocks st
                JOIN collection_points cp ON cp.id = st.collection_point_id
                JOIN shelters s ON s.id = :shelterId
                WHERE cp.is_active = TRUE
                  AND st.category_id = :categoryId
                  AND st.condition <> 'DAMAGED'
                  AND st.available_quantity > 0
                  AND ST_DWithin(cp.location, s.location, :maxDistanceMeters)
                ORDER BY
                    distance_km ASC,
                    CASE st.condition WHEN 'GOOD' THEN 0 ELSE 1 END ASC,
                    st.available_quantity DESC
                """;

        List<Object[]> rows = entityManager.createNativeQuery(sql)
                .setParameter("shelterId", shelterId)
                .setParameter("categoryId", categoryId)
                .setParameter("maxDistanceMeters", maxDistanceKm * 1000.0)
                .getResultList();

        return rows.stream().map(row -> new CandidateRow(
                UUID.fromString(row[0].toString()),
                UUID.fromString(row[1].toString()),
                (String) row[2],
                (String) row[3],
                ItemCondition.valueOf((String) row[4]),
                ((Number) row[5]).intValue(),
                ((Number) row[6]).doubleValue()
        )).toList();
    }

    @Override
    public double computeDistanceKm(UUID collectionPointId, UUID shelterId) {
        String sql = """
                SELECT ROUND((ST_Distance(cp.location, s.location) / 1000.0)::numeric, 3)::double precision
                FROM collection_points cp, shelters s
                WHERE cp.id = :cpId AND s.id = :shelterId
                """;
        Number result = (Number) entityManager.createNativeQuery(sql)
                .setParameter("cpId", collectionPointId)
                .setParameter("shelterId", shelterId)
                .getSingleResult();
        return result.doubleValue();
    }
}
