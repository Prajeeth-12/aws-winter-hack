package com.blanketrun.shelter.repository;

import com.blanketrun.shelter.entity.Shelter;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShelterRepository extends JpaRepository<Shelter, UUID> {
    Page<Shelter> findByActiveTrue(Pageable pageable);

    Page<Shelter> findByCityIgnoreCase(String city, Pageable pageable);

    long countByActiveTrue();
}
