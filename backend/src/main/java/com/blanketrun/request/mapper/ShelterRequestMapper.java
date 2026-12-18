package com.blanketrun.request.mapper;

import com.blanketrun.request.dto.ShelterRequestResponse;
import com.blanketrun.request.entity.ShelterRequest;
import org.springframework.stereotype.Component;

@Component
public class ShelterRequestMapper {

    public ShelterRequestResponse toResponse(ShelterRequest request) {
        return new ShelterRequestResponse(
                request.getId(),
                request.getShelter().getId(),
                request.getShelter().getName(),
                request.getRequestedBy().getId(),
                request.getRequestedBy().getFullName(),
                request.getCategory().getId(),
                request.getCategory().getCode(),
                request.getCategory().getName(),
                request.getRequestedQuantity(),
                request.getAllocatedQuantity(),
                request.getRemainingQuantity(),
                request.getPriority(),
                request.getStatus(),
                request.getNeededBy(),
                request.getNotes(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
