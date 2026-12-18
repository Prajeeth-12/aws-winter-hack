package com.blanketrun.inventory.repository;

import com.blanketrun.inventory.entity.ItemCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemCategoryRepository extends JpaRepository<ItemCategory, UUID> {
    List<ItemCategory> findByActiveTrueOrderByNameAsc();

    Optional<ItemCategory> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);
}
