package com.blanketrun.shelter.service;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.common.exception.BadRequestException;
import com.blanketrun.common.exception.ResourceNotFoundException;
import com.blanketrun.shelter.dto.CreateShelterRequest;
import com.blanketrun.shelter.dto.ShelterResponse;
import com.blanketrun.shelter.entity.Shelter;
import com.blanketrun.shelter.mapper.ShelterMapper;
import com.blanketrun.shelter.repository.ShelterRepository;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShelterServiceImpl implements ShelterService {

    private final ShelterRepository shelterRepository;
    private final UserRepository userRepository;
    private final ShelterMapper mapper;

    public ShelterServiceImpl(
            ShelterRepository shelterRepository,
            UserRepository userRepository,
            ShelterMapper mapper
    ) {
        this.shelterRepository = shelterRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public ShelterResponse create(CreateShelterRequest request) {
        Shelter shelter = new Shelter();
        shelter.setName(request.name().trim());
        shelter.setAddress(request.address().trim());
        shelter.setCity(request.city().trim());
        shelter.setState(request.state().trim());
        shelter.setPostalCode(request.postalCode().trim());
        shelter.setLatitude(request.latitude());
        shelter.setLongitude(request.longitude());
        shelter.setCapacity(request.capacity());
        shelter.setActive(true);

        if (request.managerId() != null) {
            shelter.setManager(resolveShelterManager(request.managerId()));
        }

        return mapper.toResponse(shelterRepository.save(shelter));
    }

    @Override
    @Transactional(readOnly = true)
    public ShelterResponse getById(UUID id) {
        Shelter shelter = shelterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelter not found"));
        return mapper.toResponse(shelter);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShelterResponse> list(boolean activeOnly, String city, Pageable pageable) {
        Page<Shelter> page;
        if (city != null && !city.isBlank()) {
            page = shelterRepository.findByCityIgnoreCase(city.trim(), pageable);
        } else if (activeOnly) {
            page = shelterRepository.findByActiveTrue(pageable);
        } else {
            page = shelterRepository.findAll(pageable);
        }
        return PageResponse.from(page.map(mapper::toResponse));
    }

    @Override
    @Transactional
    public ShelterResponse assignManager(UUID id, UUID managerId) {
        Shelter shelter = shelterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelter not found"));
        shelter.setManager(resolveShelterManager(managerId));
        return mapper.toResponse(shelterRepository.save(shelter));
    }

    @Override
    @Transactional
    public ShelterResponse updateStatus(UUID id, boolean active) {
        Shelter shelter = shelterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shelter not found"));
        shelter.setActive(active);
        return mapper.toResponse(shelterRepository.save(shelter));
    }

    private User resolveShelterManager(UUID managerId) {
        User manager = userRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("Manager user not found"));
        if (manager.getRole() != Role.SHELTER_MANAGER) {
            throw new BadRequestException("Assigned user must have SHELTER_MANAGER role");
        }
        if (!manager.isActive()) {
            throw new BadRequestException("Assigned manager account is deactivated");
        }
        return manager;
    }
}
