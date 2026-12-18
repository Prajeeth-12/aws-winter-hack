package com.blanketrun.request.service;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.common.exception.BadRequestException;
import com.blanketrun.common.exception.ResourceNotFoundException;
import com.blanketrun.inventory.entity.ItemCategory;
import com.blanketrun.inventory.repository.ItemCategoryRepository;
import com.blanketrun.request.dto.CreateShelterRequestDto;
import com.blanketrun.request.dto.ShelterRequestResponse;
import com.blanketrun.request.entity.RequestPriority;
import com.blanketrun.request.entity.RequestStatus;
import com.blanketrun.request.entity.ShelterRequest;
import com.blanketrun.request.mapper.ShelterRequestMapper;
import com.blanketrun.request.repository.ShelterRequestRepository;
import com.blanketrun.shelter.entity.Shelter;
import com.blanketrun.shelter.repository.ShelterRepository;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShelterRequestServiceImpl implements ShelterRequestService {

    private final ShelterRequestRepository requestRepository;
    private final ShelterRepository shelterRepository;
    private final ItemCategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ShelterRequestMapper mapper;

    public ShelterRequestServiceImpl(
            ShelterRequestRepository requestRepository,
            ShelterRepository shelterRepository,
            ItemCategoryRepository categoryRepository,
            UserRepository userRepository,
            ShelterRequestMapper mapper
    ) {
        this.requestRepository = requestRepository;
        this.shelterRepository = shelterRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public ShelterRequestResponse create(CreateShelterRequestDto dto, String actorEmail) {
        User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Shelter shelter = shelterRepository.findById(dto.shelterId())
                .orElseThrow(() -> new ResourceNotFoundException("Shelter not found"));

        if (!shelter.isActive()) {
            throw new BadRequestException("Cannot submit requests for an inactive shelter");
        }
        verifyShelterAccess(actor, shelter);

        ItemCategory category = categoryRepository.findById(dto.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Item category not found"));
        if (!category.isActive()) {
            throw new BadRequestException("Item category is inactive: " + category.getCode());
        }

        ShelterRequest entity = new ShelterRequest();
        entity.setShelter(shelter);
        entity.setRequestedBy(actor);
        entity.setCategory(category);
        entity.setRequestedQuantity(dto.requestedQuantity());
        entity.setAllocatedQuantity(0);
        entity.setPriority(dto.priority());
        entity.setStatus(RequestStatus.OPEN);
        entity.setNeededBy(dto.neededBy());
        entity.setNotes(dto.notes() != null ? dto.notes().trim() : null);

        return mapper.toResponse(requestRepository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public ShelterRequestResponse getById(UUID id) {
        ShelterRequest request = requestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelter request not found"));
        return mapper.toResponse(request);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShelterRequestResponse> list(
            UUID shelterId,
            RequestStatus status,
            RequestPriority priority,
            Pageable pageable
    ) {
        return PageResponse.from(
                requestRepository.search(shelterId, status, priority, pageable).map(mapper::toResponse)
        );
    }

    @Override
    @Transactional
    public ShelterRequestResponse cancel(UUID id, String actorEmail) {
        User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ShelterRequest request = requestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelter request not found"));

        verifyShelterAccess(actor, request.getShelter());

        if (request.getStatus() == RequestStatus.CANCELLED || request.getStatus() == RequestStatus.FULFILLED) {
            throw new BadRequestException("Request is already " + request.getStatus());
        }
        if (request.getAllocatedQuantity() > 0) {
            throw new BadRequestException("Cannot cancel request with active allocations; cancel allocations first");
        }

        request.setStatus(RequestStatus.CANCELLED);
        return mapper.toResponse(requestRepository.save(request));
    }

    private void verifyShelterAccess(User actor, Shelter shelter) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (shelter.getManager() == null || !shelter.getManager().getId().equals(actor.getId())) {
            throw new AccessDeniedException("You are not assigned as manager of this shelter");
        }
    }
}
