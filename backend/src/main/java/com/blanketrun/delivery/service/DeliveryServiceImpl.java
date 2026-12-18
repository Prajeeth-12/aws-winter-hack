package com.blanketrun.delivery.service;

import com.blanketrun.allocation.entity.Allocation;
import com.blanketrun.allocation.entity.AllocationStatus;
import com.blanketrun.allocation.repository.AllocationRepository;
import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.common.exception.BadRequestException;
import com.blanketrun.common.exception.ConflictException;
import com.blanketrun.common.exception.ResourceNotFoundException;
import com.blanketrun.delivery.dto.ConfirmDeliveryRequest;
import com.blanketrun.delivery.dto.DeliveryTaskResponse;
import com.blanketrun.delivery.entity.DeliveryStatus;
import com.blanketrun.delivery.entity.DeliveryTask;
import com.blanketrun.delivery.mapper.DeliveryMapper;
import com.blanketrun.delivery.repository.DeliveryTaskRepository;
import com.blanketrun.inventory.service.InventoryService;
import com.blanketrun.notification.service.NotificationService;
import com.blanketrun.request.entity.RequestStatus;
import com.blanketrun.request.entity.ShelterRequest;
import com.blanketrun.request.repository.ShelterRequestRepository;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryTaskRepository deliveryTaskRepository;
    private final AllocationRepository allocationRepository;
    private final ShelterRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;
    private final NotificationService notificationService;
    private final DeliveryMapper mapper;

    public DeliveryServiceImpl(
            DeliveryTaskRepository deliveryTaskRepository,
            AllocationRepository allocationRepository,
            ShelterRequestRepository requestRepository,
            UserRepository userRepository,
            InventoryService inventoryService,
            NotificationService notificationService,
            DeliveryMapper mapper
    ) {
        this.deliveryTaskRepository = deliveryTaskRepository;
        this.allocationRepository = allocationRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.inventoryService = inventoryService;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void createForAllocation(Allocation allocation) {
        DeliveryTask task = new DeliveryTask();
        task.setAllocation(allocation);
        task.setCollectionPoint(allocation.getCollectionPoint());
        task.setShelter(allocation.getShelterRequest().getShelter());
        task.setStatus(DeliveryStatus.AVAILABLE);
        deliveryTaskRepository.save(task);
    }

    @Override
    @Transactional
    public void cancelForAllocation(UUID allocationId) {
        deliveryTaskRepository.findByAllocationId(allocationId).ifPresent(task -> {
            if (task.getStatus() != DeliveryStatus.AVAILABLE && task.getStatus() != DeliveryStatus.CLAIMED) {
                throw new BadRequestException("Cannot cancel allocation after delivery pickup");
            }
            task.setStatus(DeliveryStatus.CANCELLED);
            deliveryTaskRepository.save(task);
        });
    }

    @Override
    @Transactional
    public DeliveryTaskResponse claimTask(UUID taskId, String volunteerEmail) {
        User volunteer = findUser(volunteerEmail);
        if (volunteer.getRole() != Role.DELIVERY_VOLUNTEER) {
            throw new AccessDeniedException("Only delivery volunteers can claim delivery tasks");
        }

        int updated = deliveryTaskRepository.claimAtomically(taskId, volunteer, Instant.now());
        if (updated == 0) {
            if (!deliveryTaskRepository.existsById(taskId)) {
                throw new ResourceNotFoundException("Delivery task not found");
            }
            throw new ConflictException("Delivery task has already been claimed or is no longer available");
        }

        DeliveryTask task = deliveryTaskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found"));

        notificationService.notifyUser(
                task.getCollectionPoint().getManager(),
                "DELIVERY_CLAIMED",
                "Delivery Task Claimed",
                volunteer.getFullName() + " claimed delivery #" + task.getId() + " for " + task.getShelter().getName(),
                "DELIVERY_TASK",
                task.getId()
        );

        return mapper.toResponse(task);
    }

    @Override
    @Transactional
    public DeliveryTaskResponse unclaimTask(UUID taskId, String volunteerEmail) {
        User volunteer = findUser(volunteerEmail);
        DeliveryTask task = lockAndVerifyVolunteer(taskId, volunteer, DeliveryStatus.CLAIMED);

        task.setVolunteer(null);
        task.setClaimedAt(null);
        task.setStatus(DeliveryStatus.AVAILABLE);
        DeliveryTask saved = deliveryTaskRepository.save(task);

        notificationService.notifyUser(
                saved.getCollectionPoint().getManager(),
                "DELIVERY_UNCLAIMED",
                "Delivery Task Released",
                volunteer.getFullName() + " released delivery #" + saved.getId() + " back to AVAILABLE.",
                "DELIVERY_TASK",
                saved.getId()
        );

        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryTaskResponse failDelivery(UUID taskId, String reason, String actorEmail) {
        User actor = findUser(actorEmail);
        DeliveryTask task = deliveryTaskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found"));

        boolean isAssignedVolunteer = task.getVolunteer() != null && task.getVolunteer().getId().equals(actor.getId());
        if (actor.getRole() != Role.ADMIN && !isAssignedVolunteer) {
            throw new AccessDeniedException("Only the assigned volunteer or an admin can mark a delivery failed");
        }
        if (task.getStatus() != DeliveryStatus.PICKED_UP && task.getStatus() != DeliveryStatus.IN_TRANSIT) {
            throw new BadRequestException("Only PICKED_UP or IN_TRANSIT deliveries can be marked FAILED");
        }

        task.setStatus(DeliveryStatus.FAILED);
        task.setConfirmationNotes(reason != null && !reason.isBlank() ? reason.trim() : "Delivery failed in transit");
        DeliveryTask saved = deliveryTaskRepository.save(task);

        notificationService.notifyUser(
                saved.getShelter().getManager(),
                "DELIVERY_FAILED",
                "Delivery Failed",
                "Delivery #" + saved.getId() + " from " + saved.getCollectionPoint().getName() + " could not be completed.",
                "DELIVERY_TASK",
                saved.getId()
        );

        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryTaskResponse markPickedUp(UUID taskId, String volunteerEmail) {
        User volunteer = findUser(volunteerEmail);
        DeliveryTask task = lockAndVerifyVolunteer(taskId, volunteer, DeliveryStatus.CLAIMED);

        task.setStatus(DeliveryStatus.PICKED_UP);
        task.setPickedUpAt(Instant.now());

        Allocation allocation = allocationRepository.findByIdForUpdate(task.getAllocation().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found"));
        allocation.setStatus(AllocationStatus.DISPATCHED);
        allocationRepository.save(allocation);

        inventoryService.dispatchStock(
                allocation.getInventoryStock().getId(),
                allocation.getAllocatedQuantity(),
                allocation.getId(),
                volunteer
        );

        ShelterRequest request = requestRepository.findByIdForUpdate(allocation.getShelterRequest().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Shelter request not found"));
        if (request.getStatus() == RequestStatus.OPEN
                || request.getStatus() == RequestStatus.PARTIALLY_ALLOCATED
                || request.getStatus() == RequestStatus.FULLY_ALLOCATED) {
            request.setStatus(RequestStatus.IN_DELIVERY);
            requestRepository.save(request);
        }

        return mapper.toResponse(deliveryTaskRepository.save(task));
    }

    @Override
    @Transactional
    public DeliveryTaskResponse markInTransit(UUID taskId, String volunteerEmail) {
        User volunteer = findUser(volunteerEmail);
        DeliveryTask task = lockAndVerifyVolunteer(taskId, volunteer, DeliveryStatus.PICKED_UP);

        task.setStatus(DeliveryStatus.IN_TRANSIT);
        task.setInTransitAt(Instant.now());
        return mapper.toResponse(deliveryTaskRepository.save(task));
    }

    @Override
    @Transactional
    public DeliveryTaskResponse markDelivered(UUID taskId, String volunteerEmail) {
        User volunteer = findUser(volunteerEmail);
        DeliveryTask task = lockAndVerifyVolunteer(taskId, volunteer, DeliveryStatus.IN_TRANSIT);

        task.setStatus(DeliveryStatus.DELIVERED);
        task.setDeliveredAt(Instant.now());
        DeliveryTask saved = deliveryTaskRepository.save(task);

        notificationService.notifyUser(
                saved.getShelter().getManager(),
                "DELIVERY_ARRIVED",
                "Delivery Awaiting Confirmation",
                "Supplies from " + saved.getCollectionPoint().getName() + " have been delivered and await confirmation.",
                "DELIVERY_TASK",
                saved.getId()
        );

        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryTaskResponse confirmDelivery(UUID taskId, ConfirmDeliveryRequest request, String actorEmail) {
        User actor = findUser(actorEmail);
        DeliveryTask task = deliveryTaskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found"));

        if (actor.getRole() != Role.ADMIN) {
            User shelterMgr = task.getShelter().getManager();
            if (shelterMgr == null || !shelterMgr.getId().equals(actor.getId())) {
                throw new AccessDeniedException("You are not assigned as manager of this shelter");
            }
        }

        if (task.getStatus() != DeliveryStatus.DELIVERED) {
            throw new BadRequestException("Delivery must be in DELIVERED state before confirmation");
        }

        task.setStatus(DeliveryStatus.CONFIRMED);
        task.setConfirmedBy(actor);
        task.setConfirmedAt(Instant.now());
        task.setConfirmationNotes(request != null && request.confirmationNotes() != null
                ? request.confirmationNotes().trim() : null);
        DeliveryTask saved = deliveryTaskRepository.save(task);

        Allocation allocation = allocationRepository.findByIdForUpdate(saved.getAllocation().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found"));
        allocation.setStatus(AllocationStatus.DELIVERED);
        allocationRepository.save(allocation);

        ShelterRequest shelterRequest = requestRepository.findByIdForUpdate(allocation.getShelterRequest().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Shelter request not found"));

        boolean hasPendingAllocations = allocationRepository.existsByShelterRequestIdAndStatusNotIn(
                shelterRequest.getId(),
                List.of(AllocationStatus.DELIVERED, AllocationStatus.CANCELLED)
        );
        if (!hasPendingAllocations && shelterRequest.getAllocatedQuantity() >= shelterRequest.getRequestedQuantity()) {
            shelterRequest.setStatus(RequestStatus.FULFILLED);
            requestRepository.save(shelterRequest);
        }

        notificationService.notifyUser(
                saved.getVolunteer(),
                "DELIVERY_CONFIRMED",
                "Delivery Confirmed",
                "Your delivery to " + saved.getShelter().getName() + " was confirmed.",
                "DELIVERY_TASK",
                saved.getId()
        );

        return mapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryTaskResponse getById(UUID taskId) {
        DeliveryTask task = deliveryTaskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found"));
        return mapper.toResponse(task);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DeliveryTaskResponse> list(
            DeliveryStatus status,
            boolean myTasks,
            UUID shelterId,
            UUID collectionPointId,
            String currentUserEmail,
            Pageable pageable
    ) {
        UUID volunteerId = myTasks ? findUser(currentUserEmail).getId() : null;
        return PageResponse.from(
                deliveryTaskRepository.search(status, volunteerId, shelterId, collectionPointId, pageable)
                        .map(mapper::toResponse)
        );
    }

    private DeliveryTask lockAndVerifyVolunteer(UUID taskId, User volunteer, DeliveryStatus expectedStatus) {
        DeliveryTask task = deliveryTaskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found"));

        if (task.getVolunteer() == null || !task.getVolunteer().getId().equals(volunteer.getId())) {
            throw new AccessDeniedException("This delivery task is not assigned to you");
        }
        if (task.getStatus() != expectedStatus) {
            throw new BadRequestException("Invalid delivery transition from " + task.getStatus() + "; expected " + expectedStatus);
        }
        return task;
    }

    private User findUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
