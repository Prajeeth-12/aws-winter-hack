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
import com.blanketrun.delivery.dto.RerouteDeliveryRequest;
import com.blanketrun.delivery.entity.DeliveryStatus;
import com.blanketrun.delivery.entity.DeliveryTask;
import com.blanketrun.delivery.mapper.DeliveryMapper;
import com.blanketrun.delivery.repository.DeliveryTaskRepository;
import com.blanketrun.inventory.service.InventoryService;
import com.blanketrun.matching.repository.MatchingRepository;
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
    private final MatchingRepository matchingRepository;
    private final NotificationService notificationService;
    private final DeliveryMapper mapper;

    public DeliveryServiceImpl(
            DeliveryTaskRepository deliveryTaskRepository,
            AllocationRepository allocationRepository,
            ShelterRequestRepository requestRepository,
            UserRepository userRepository,
            InventoryService inventoryService,
            MatchingRepository matchingRepository,
            NotificationService notificationService,
            DeliveryMapper mapper
    ) {
        this.deliveryTaskRepository = deliveryTaskRepository;
        this.allocationRepository = allocationRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.inventoryService = inventoryService;
        this.matchingRepository = matchingRepository;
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
        deliveryTaskRepository.findByAllocationIdForUpdate(allocationId).ifPresent(task -> {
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
    @Transactional
    public DeliveryTaskResponse rerouteDelivery(UUID taskId, RerouteDeliveryRequest dto, String actorEmail) {
        findUser(actorEmail);
        DeliveryTask task = deliveryTaskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found"));

        if (task.getStatus() != DeliveryStatus.PICKED_UP && task.getStatus() != DeliveryStatus.IN_TRANSIT) {
            throw new BadRequestException("Only PICKED_UP or IN_TRANSIT deliveries can be rerouted");
        }

        Allocation allocation = allocationRepository.findByIdForUpdate(task.getAllocation().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found"));
        if (allocation.getStatus() != AllocationStatus.DISPATCHED) {
            throw new BadRequestException("Only DISPATCHED allocations can be rerouted");
        }

        UUID sourceRequestId = allocation.getShelterRequest().getId();
        UUID targetRequestId = dto.targetShelterRequestId();
        if (sourceRequestId.equals(targetRequestId)) {
            throw new BadRequestException("Target shelter request must be different from the current request");
        }

        // Lock both ShelterRequests in deterministic UUID order to prevent A->B / B->A deadlocks
        ShelterRequest sourceRequest;
        ShelterRequest targetRequest;
        if (sourceRequestId.compareTo(targetRequestId) < 0) {
            sourceRequest = requestRepository.findByIdForUpdate(sourceRequestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Source shelter request not found"));
            targetRequest = requestRepository.findByIdForUpdate(targetRequestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Target shelter request not found"));
        } else {
            targetRequest = requestRepository.findByIdForUpdate(targetRequestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Target shelter request not found"));
            sourceRequest = requestRepository.findByIdForUpdate(sourceRequestId)
                    .orElseThrow(() -> new ResourceNotFoundException("Source shelter request not found"));
        }

        if (!targetRequest.getShelter().isActive()) {
            throw new BadRequestException("Target shelter is inactive");
        }
        if (targetRequest.getStatus() != RequestStatus.OPEN
                && targetRequest.getStatus() != RequestStatus.PARTIALLY_ALLOCATED
                && targetRequest.getStatus() != RequestStatus.IN_DELIVERY) {
            throw new BadRequestException("Target shelter request is not open for rerouting (status: "
                    + targetRequest.getStatus() + ")");
        }
        if (!targetRequest.getCategory().getId().equals(sourceRequest.getCategory().getId())) {
            throw new BadRequestException("Target shelter request category does not match dispatched items");
        }

        int qty = allocation.getAllocatedQuantity();
        if (qty > targetRequest.getRemainingQuantity()) {
            throw new BadRequestException(
                    "Delivery quantity (" + qty + ") exceeds target request remaining quantity ("
                            + targetRequest.getRemainingQuantity() + ")"
            );
        }

        double newDistanceKm = matchingRepository.computeDistanceKm(
                task.getCollectionPoint().getId(),
                targetRequest.getShelter().getId()
        );
        String oldShelterName = task.getShelter().getName();
        User oldShelterManager = task.getShelter().getManager();

        allocation.setShelterRequest(targetRequest);
        allocation.setDistanceKm(newDistanceKm);
        allocationRepository.save(allocation);

        sourceRequest.setAllocatedQuantity(Math.max(0, sourceRequest.getAllocatedQuantity() - qty));
        recalculateRequestStatus(sourceRequest);
        requestRepository.save(sourceRequest);

        targetRequest.setAllocatedQuantity(targetRequest.getAllocatedQuantity() + qty);
        targetRequest.setStatus(RequestStatus.IN_DELIVERY);
        requestRepository.save(targetRequest);

        String reason = dto.reason() != null && !dto.reason().isBlank() ? dto.reason().trim() : "Shelter needs changed";
        task.setShelter(targetRequest.getShelter());
        task.setConfirmationNotes("Rerouted from " + oldShelterName + " to " + targetRequest.getShelter().getName()
                + ": " + reason);
        DeliveryTask saved = deliveryTaskRepository.save(task);

        notificationService.notifyUser(
                saved.getVolunteer(),
                "DELIVERY_REROUTED",
                "Delivery Rerouted",
                "Delivery #" + saved.getId() + " has been rerouted from " + oldShelterName
                        + " to " + targetRequest.getShelter().getName()
                        + " (" + targetRequest.getShelter().getAddress() + ").",
                "DELIVERY_TASK",
                saved.getId()
        );
        notificationService.notifyUser(
                oldShelterManager,
                "DELIVERY_REROUTED_AWAY",
                "Delivery Redirected",
                "In-transit delivery #" + saved.getId() + " (" + qty + " units) was redirected: " + reason,
                "DELIVERY_TASK",
                saved.getId()
        );
        notificationService.notifyUser(
                targetRequest.getShelter().getManager(),
                "DELIVERY_REROUTED_TO",
                "Incoming Rerouted Delivery",
                "In-transit delivery #" + saved.getId() + " (" + qty + " units) was rerouted to "
                        + targetRequest.getShelter().getName() + ".",
                "DELIVERY_TASK",
                saved.getId()
        );

        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryTaskResponse requestReturnToHub(UUID taskId, String reason, String actorEmail) {
        User actor = findUser(actorEmail);
        DeliveryTask task = deliveryTaskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found"));

        boolean isAssignedVolunteer = task.getVolunteer() != null && task.getVolunteer().getId().equals(actor.getId());
        if (actor.getRole() != Role.ADMIN && !isAssignedVolunteer) {
            throw new AccessDeniedException("Only the assigned volunteer or an admin can initiate a return to hub");
        }
        if (task.getStatus() != DeliveryStatus.PICKED_UP && task.getStatus() != DeliveryStatus.IN_TRANSIT) {
            throw new BadRequestException("Only PICKED_UP or IN_TRANSIT deliveries can be returned to hub");
        }

        String note = reason != null && !reason.isBlank() ? reason.trim() : "Shelter no longer needs delivery";
        task.setStatus(DeliveryStatus.RETURN_REQUESTED);
        task.setConfirmationNotes("Return requested: " + note);
        DeliveryTask saved = deliveryTaskRepository.save(task);

        notificationService.notifyUser(
                saved.getCollectionPoint().getManager(),
                "DELIVERY_RETURN_REQUESTED",
                "Return to Hub Requested",
                "Delivery #" + saved.getId() + " is returning to " + saved.getCollectionPoint().getName()
                        + ". Please confirm receipt to restore stock.",
                "DELIVERY_TASK",
                saved.getId()
        );
        notificationService.notifyUser(
                saved.getShelter().getManager(),
                "DELIVERY_RETURN_REQUESTED",
                "Delivery Returning to Hub",
                "Delivery #" + saved.getId() + " is returning to " + saved.getCollectionPoint().getName() + ": " + note,
                "DELIVERY_TASK",
                saved.getId()
        );

        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryTaskResponse confirmReturnToHub(UUID taskId, String notes, String actorEmail) {
        User actor = findUser(actorEmail);
        DeliveryTask task = deliveryTaskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery task not found"));

        if (actor.getRole() != Role.ADMIN) {
            User cpManager = task.getCollectionPoint().getManager();
            if (cpManager == null || !cpManager.getId().equals(actor.getId())) {
                throw new AccessDeniedException("You are not assigned as manager of this collection point");
            }
        }
        if (task.getStatus() != DeliveryStatus.RETURN_REQUESTED) {
            throw new BadRequestException("Delivery must be in RETURN_REQUESTED state before confirming return");
        }

        Allocation allocation = allocationRepository.findByIdForUpdate(task.getAllocation().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found"));
        if (allocation.getStatus() != AllocationStatus.DISPATCHED) {
            throw new BadRequestException("Allocation must be in DISPATCHED state to confirm return");
        }

        ShelterRequest shelterRequest = requestRepository.findByIdForUpdate(allocation.getShelterRequest().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Shelter request not found"));

        String returnNote = notes != null && !notes.isBlank() ? notes.trim() : "Returned delivery received at hub";
        inventoryService.returnStock(
                allocation.getInventoryStock().getId(),
                allocation.getAllocatedQuantity(),
                allocation.getId(),
                actor,
                returnNote
        );

        allocation.setStatus(AllocationStatus.CANCELLED);
        allocationRepository.save(allocation);

        shelterRequest.setAllocatedQuantity(
                Math.max(0, shelterRequest.getAllocatedQuantity() - allocation.getAllocatedQuantity())
        );
        recalculateRequestStatus(shelterRequest);
        requestRepository.save(shelterRequest);

        Instant now = Instant.now();
        task.setStatus(DeliveryStatus.RETURNED);
        task.setReturnedAt(now);
        task.setConfirmedBy(actor);
        task.setConfirmedAt(now);
        task.setConfirmationNotes(returnNote);
        DeliveryTask saved = deliveryTaskRepository.save(task);

        notificationService.notifyUser(
                saved.getVolunteer(),
                "DELIVERY_RETURN_CONFIRMED",
                "Return Confirmed",
                "Return of delivery #" + saved.getId() + " at " + saved.getCollectionPoint().getName()
                        + " has been confirmed.",
                "DELIVERY_TASK",
                saved.getId()
        );
        notificationService.notifyUser(
                saved.getShelter().getManager(),
                "DELIVERY_RETURNED_TO_HUB",
                "Delivery Returned to Hub",
                "Delivery #" + saved.getId() + " was returned to " + saved.getCollectionPoint().getName()
                        + " and stock has been restored.",
                "DELIVERY_TASK",
                saved.getId()
        );

        return mapper.toResponse(saved);
    }

    private void recalculateRequestStatus(ShelterRequest request) {
        boolean hasDispatched = allocationRepository.existsByShelterRequestIdAndStatus(
                request.getId(), AllocationStatus.DISPATCHED);
        boolean hasPending = allocationRepository.existsByShelterRequestIdAndStatusNotIn(
                request.getId(), List.of(AllocationStatus.DELIVERED, AllocationStatus.CANCELLED));

        if (!hasPending && request.getAllocatedQuantity() >= request.getRequestedQuantity()
                && request.getAllocatedQuantity() > 0) {
            request.setStatus(RequestStatus.FULFILLED);
        } else if (hasDispatched) {
            request.setStatus(RequestStatus.IN_DELIVERY);
        } else if (request.getAllocatedQuantity() <= 0) {
            request.setStatus(RequestStatus.OPEN);
        } else if (request.getAllocatedQuantity() < request.getRequestedQuantity()) {
            request.setStatus(RequestStatus.PARTIALLY_ALLOCATED);
        } else {
            request.setStatus(RequestStatus.FULLY_ALLOCATED);
        }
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
