package com.blanketrun.request.repository;

import com.blanketrun.request.entity.RequestPriority;
import com.blanketrun.request.entity.RequestStatus;
import com.blanketrun.request.entity.ShelterRequest;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShelterRequestRepository extends JpaRepository<ShelterRequest, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ShelterRequest r WHERE r.id = :id")
    Optional<ShelterRequest> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT r FROM ShelterRequest r
            WHERE (:shelterId IS NULL OR r.shelter.id = :shelterId)
              AND (:status IS NULL OR r.status = :status)
              AND (:priority IS NULL OR r.priority = :priority)
            """)
    Page<ShelterRequest> search(
            @Param("shelterId") UUID shelterId,
            @Param("status") RequestStatus status,
            @Param("priority") RequestPriority priority,
            Pageable pageable
    );

    long countByStatus(RequestStatus status);
}
