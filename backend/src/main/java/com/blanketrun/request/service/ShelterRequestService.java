package com.blanketrun.request.service;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.request.dto.CreateShelterRequestDto;
import com.blanketrun.request.dto.ShelterRequestResponse;
import com.blanketrun.request.dto.UpdateShelterRequestDto;
import com.blanketrun.request.entity.RequestPriority;
import com.blanketrun.request.entity.RequestStatus;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface ShelterRequestService {
    ShelterRequestResponse create(CreateShelterRequestDto request, String actorEmail);

    ShelterRequestResponse getById(UUID id);

    PageResponse<ShelterRequestResponse> list(UUID shelterId, RequestStatus status, RequestPriority priority, Pageable pageable);

    ShelterRequestResponse cancel(UUID id, String actorEmail);

    ShelterRequestResponse update(UUID id, UpdateShelterRequestDto request, String actorEmail);
}
