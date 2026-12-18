package com.blanketrun.collection.mapper;

import com.blanketrun.collection.dto.CollectionPointResponse;
import com.blanketrun.collection.entity.CollectionPoint;
import com.blanketrun.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class CollectionPointMapper {

    public CollectionPointResponse toResponse(CollectionPoint cp) {
        User manager = cp.getManager();
        return new CollectionPointResponse(
                cp.getId(),
                cp.getName(),
                cp.getAddress(),
                cp.getCity(),
                cp.getState(),
                cp.getPostalCode(),
                cp.getLatitude(),
                cp.getLongitude(),
                manager != null ? manager.getId() : null,
                manager != null ? manager.getFullName() : null,
                cp.getCapacityUnits(),
                cp.isActive(),
                cp.getCreatedAt(),
                cp.getUpdatedAt()
        );
    }
}
