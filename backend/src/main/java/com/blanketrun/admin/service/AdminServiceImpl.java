package com.blanketrun.admin.service;

import com.blanketrun.admin.dto.AdminOverviewResponse;
import com.blanketrun.collection.repository.CollectionPointRepository;
import com.blanketrun.delivery.entity.DeliveryStatus;
import com.blanketrun.delivery.repository.DeliveryTaskRepository;
import com.blanketrun.inventory.repository.InventoryStockRepository;
import com.blanketrun.request.entity.RequestStatus;
import com.blanketrun.request.repository.ShelterRequestRepository;
import com.blanketrun.shelter.repository.ShelterRepository;
import com.blanketrun.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final CollectionPointRepository collectionPointRepository;
    private final ShelterRepository shelterRepository;
    private final ShelterRequestRepository requestRepository;
    private final DeliveryTaskRepository deliveryTaskRepository;
    private final InventoryStockRepository stockRepository;

    public AdminServiceImpl(
            UserRepository userRepository,
            CollectionPointRepository collectionPointRepository,
            ShelterRepository shelterRepository,
            ShelterRequestRepository requestRepository,
            DeliveryTaskRepository deliveryTaskRepository,
            InventoryStockRepository stockRepository
    ) {
        this.userRepository = userRepository;
        this.collectionPointRepository = collectionPointRepository;
        this.shelterRepository = shelterRepository;
        this.requestRepository = requestRepository;
        this.deliveryTaskRepository = deliveryTaskRepository;
        this.stockRepository = stockRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminOverviewResponse getOverview() {
        return new AdminOverviewResponse(
                userRepository.count(),
                collectionPointRepository.countByActiveTrue(),
                shelterRepository.countByActiveTrue(),
                requestRepository.countByStatus(RequestStatus.OPEN),
                requestRepository.countByStatus(RequestStatus.PARTIALLY_ALLOCATED),
                deliveryTaskRepository.countByStatus(DeliveryStatus.AVAILABLE),
                deliveryTaskRepository.countByStatus(DeliveryStatus.IN_TRANSIT),
                deliveryTaskRepository.countByStatus(DeliveryStatus.CONFIRMED),
                stockRepository.sumAllocatableAvailableQuantity()
        );
    }
}
