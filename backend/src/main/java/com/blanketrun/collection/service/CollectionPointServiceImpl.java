package com.blanketrun.collection.service;

import com.blanketrun.collection.dto.CollectionPointResponse;
import com.blanketrun.collection.dto.CreateCollectionPointRequest;
import com.blanketrun.collection.entity.CollectionPoint;
import com.blanketrun.collection.mapper.CollectionPointMapper;
import com.blanketrun.collection.repository.CollectionPointRepository;
import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.common.exception.BadRequestException;
import com.blanketrun.common.exception.ResourceNotFoundException;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollectionPointServiceImpl implements CollectionPointService {

    private final CollectionPointRepository collectionPointRepository;
    private final UserRepository userRepository;
    private final CollectionPointMapper mapper;

    public CollectionPointServiceImpl(
            CollectionPointRepository collectionPointRepository,
            UserRepository userRepository,
            CollectionPointMapper mapper
    ) {
        this.collectionPointRepository = collectionPointRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public CollectionPointResponse create(CreateCollectionPointRequest request) {
        CollectionPoint cp = new CollectionPoint();
        cp.setName(request.name().trim());
        cp.setAddress(request.address().trim());
        cp.setCity(request.city().trim());
        cp.setState(request.state().trim());
        cp.setPostalCode(request.postalCode().trim());
        cp.setLatitude(request.latitude());
        cp.setLongitude(request.longitude());
        cp.setCapacityUnits(request.capacityUnits());
        cp.setActive(true);

        if (request.managerId() != null) {
            cp.setManager(resolveCollectionManager(request.managerId()));
        }

        return mapper.toResponse(collectionPointRepository.save(cp));
    }

    @Override
    @Transactional(readOnly = true)
    public CollectionPointResponse getById(UUID id) {
        CollectionPoint cp = collectionPointRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Collection point not found"));
        return mapper.toResponse(cp);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CollectionPointResponse> list(boolean activeOnly, String city, Pageable pageable) {
        Page<CollectionPoint> page;
        if (city != null && !city.isBlank()) {
            page = collectionPointRepository.findByCityIgnoreCase(city.trim(), pageable);
        } else if (activeOnly) {
            page = collectionPointRepository.findByActiveTrue(pageable);
        } else {
            page = collectionPointRepository.findAll(pageable);
        }
        return PageResponse.from(page.map(mapper::toResponse));
    }

    @Override
    @Transactional
    public CollectionPointResponse assignManager(UUID id, UUID managerId) {
        CollectionPoint cp = collectionPointRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Collection point not found"));
        cp.setManager(resolveCollectionManager(managerId));
        return mapper.toResponse(collectionPointRepository.save(cp));
    }

    @Override
    @Transactional
    public CollectionPointResponse updateStatus(UUID id, boolean active) {
        CollectionPoint cp = collectionPointRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Collection point not found"));
        cp.setActive(active);
        return mapper.toResponse(collectionPointRepository.save(cp));
    }

    private User resolveCollectionManager(UUID managerId) {
        User manager = userRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException("Manager user not found"));
        if (manager.getRole() != Role.COLLECTION_MANAGER) {
            throw new BadRequestException("Assigned user must have COLLECTION_MANAGER role");
        }
        if (!manager.isActive()) {
            throw new BadRequestException("Assigned manager account is deactivated");
        }
        return manager;
    }
}
