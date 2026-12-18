package com.blanketrun.collection.repository;

import com.blanketrun.collection.entity.CollectionPoint;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CollectionPointRepository extends JpaRepository<CollectionPoint, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CollectionPoint c WHERE c.id = :id")
    Optional<CollectionPoint> findByIdForUpdate(@Param("id") UUID id);

    Page<CollectionPoint> findByActiveTrue(Pageable pageable);

    Page<CollectionPoint> findByCityIgnoreCase(String city, Pageable pageable);

    Page<CollectionPoint> findByManagerId(UUID managerId, Pageable pageable);

    long countByActiveTrue();
}
