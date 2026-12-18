package com.blanketrun.shelter.service;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.shelter.dto.CreateShelterRequest;
import com.blanketrun.shelter.dto.ShelterResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface ShelterService {
    ShelterResponse create(CreateShelterRequest request);

    ShelterResponse getById(UUID id);

    PageResponse<ShelterResponse> list(boolean activeOnly, String city, Pageable pageable);

    ShelterResponse assignManager(UUID id, UUID managerId);

    ShelterResponse updateStatus(UUID id, boolean active);
}
