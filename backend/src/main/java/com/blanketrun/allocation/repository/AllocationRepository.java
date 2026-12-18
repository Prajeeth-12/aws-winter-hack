package com.blanketrun.allocation.repository;

import com.blanketrun.allocation.entity.Allocation;
import com.blanketrun.allocation.entity.AllocationStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AllocationRepository extends JpaRepository<Allocation, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Allocation a WHERE a.id = :id")
    Optional<Allocation> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByShelterRequestIdAndStatusNotIn(UUID shelterRequestId, Collection<AllocationStatus> statuses);

    @Query("""
            SELECT a FROM Allocation a
            WHERE (:requestId IS NULL OR a.shelterRequest.id = :requestId)
              AND (:cpId IS NULL OR a.collectionPoint.id = :cpId)
              AND (:status IS NULL OR a.status = :status)
            """)
    Page<Allocation> search(
            @Param("requestId") UUID shelterRequestId,
            @Param("cpId") UUID collectionPointId,
            @Param("status") AllocationStatus status,
            Pageable pageable
    );
}
