package com.blanketrun.shelter.mapper;

import com.blanketrun.shelter.dto.ShelterResponse;
import com.blanketrun.shelter.entity.Shelter;
import com.blanketrun.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class ShelterMapper {

    public ShelterResponse toResponse(Shelter shelter) {
        User manager = shelter.getManager();
        return new ShelterResponse(
                shelter.getId(),
                shelter.getName(),
                shelter.getAddress(),
                shelter.getCity(),
                shelter.getState(),
                shelter.getPostalCode(),
                shelter.getLatitude(),
                shelter.getLongitude(),
                manager != null ? manager.getId() : null,
                manager != null ? manager.getFullName() : null,
                shelter.getCapacity(),
                shelter.isActive(),
                shelter.getCreatedAt(),
                shelter.getUpdatedAt()
        );
    }
}
