package com.blanketrun.allocation.mapper;

import com.blanketrun.allocation.dto.AllocationResponse;
import com.blanketrun.allocation.entity.Allocation;
import org.springframework.stereotype.Component;

@Component
public class AllocationMapper {

    public AllocationResponse toResponse(Allocation allocation) {
        return new AllocationResponse(
                allocation.getId(),
                allocation.getShelterRequest().getId(),
                allocation.getShelterRequest().getShelter().getId(),
                allocation.getShelterRequest().getShelter().getName(),
                allocation.getCollectionPoint().getId(),
                allocation.getCollectionPoint().getName(),
                allocation.getInventoryStock().getId(),
                allocation.getShelterRequest().getCategory().getCode(),
                allocation.getAllocatedQuantity(),
                allocation.getDistanceKm(),
                allocation.getStatus(),
                allocation.getAllocatedBy().getId(),
                allocation.getAllocatedBy().getFullName(),
                allocation.getCreatedAt(),
                allocation.getUpdatedAt()
        );
    }
}
