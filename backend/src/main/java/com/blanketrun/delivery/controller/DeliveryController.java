package com.blanketrun.delivery.controller;

import com.blanketrun.common.dto.PageResponse;
import com.blanketrun.delivery.dto.ConfirmDeliveryRequest;
import com.blanketrun.delivery.dto.DeliveryTaskResponse;
import com.blanketrun.delivery.dto.RerouteDeliveryRequest;
import com.blanketrun.delivery.entity.DeliveryStatus;
import com.blanketrun.delivery.service.DeliveryService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/deliveries")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @GetMapping
    public PageResponse<DeliveryTaskResponse> list(
            @RequestParam(required = false) DeliveryStatus status,
            @RequestParam(defaultValue = "false") boolean myTasks,
            @RequestParam(required = false) UUID shelterId,
            @RequestParam(required = false) UUID collectionPointId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            Authentication authentication
    ) {
        return deliveryService.list(status, myTasks, shelterId, collectionPointId, authentication.getName(), pageable);
    }

    @GetMapping("/{taskId}")
    public DeliveryTaskResponse getById(@PathVariable UUID taskId) {
        return deliveryService.getById(taskId);
    }

    @PostMapping("/{taskId}/claim")
    @PreAuthorize("hasRole('DELIVERY_VOLUNTEER')")
    public DeliveryTaskResponse claim(@PathVariable UUID taskId, Authentication authentication) {
        return deliveryService.claimTask(taskId, authentication.getName());
    }

    @PostMapping("/{taskId}/unclaim")
    @PreAuthorize("hasRole('DELIVERY_VOLUNTEER')")
    public DeliveryTaskResponse unclaim(@PathVariable UUID taskId, Authentication authentication) {
        return deliveryService.unclaimTask(taskId, authentication.getName());
    }

    @PostMapping("/{taskId}/fail")
    @PreAuthorize("hasAnyRole('ADMIN', 'DELIVERY_VOLUNTEER')")
    public DeliveryTaskResponse fail(
            @PathVariable UUID taskId,
            @Valid @RequestBody(required = false) ConfirmDeliveryRequest request,
            Authentication authentication
    ) {
        return deliveryService.failDelivery(
                taskId,
                request != null ? request.confirmationNotes() : null,
                authentication.getName()
        );
    }

    @PostMapping("/{taskId}/pickup")
    @PreAuthorize("hasRole('DELIVERY_VOLUNTEER')")
    public DeliveryTaskResponse pickup(@PathVariable UUID taskId, Authentication authentication) {
        return deliveryService.markPickedUp(taskId, authentication.getName());
    }

    @PostMapping("/{taskId}/in-transit")
    @PreAuthorize("hasRole('DELIVERY_VOLUNTEER')")
    public DeliveryTaskResponse inTransit(@PathVariable UUID taskId, Authentication authentication) {
        return deliveryService.markInTransit(taskId, authentication.getName());
    }

    @PostMapping("/{taskId}/deliver")
    @PreAuthorize("hasRole('DELIVERY_VOLUNTEER')")
    public DeliveryTaskResponse deliver(@PathVariable UUID taskId, Authentication authentication) {
        return deliveryService.markDelivered(taskId, authentication.getName());
    }

    @PostMapping("/{taskId}/confirm")
    @PreAuthorize("hasAnyRole('ADMIN', 'SHELTER_MANAGER')")
    public DeliveryTaskResponse confirm(
            @PathVariable UUID taskId,
            @Valid @RequestBody(required = false) ConfirmDeliveryRequest request,
            Authentication authentication
    ) {
        return deliveryService.confirmDelivery(taskId, request, authentication.getName());
    }

    @PostMapping("/{taskId}/reroute")
    @PreAuthorize("hasRole('ADMIN')")
    public DeliveryTaskResponse reroute(
            @PathVariable UUID taskId,
            @Valid @RequestBody RerouteDeliveryRequest request,
            Authentication authentication
    ) {
        return deliveryService.rerouteDelivery(taskId, request, authentication.getName());
    }

    @PostMapping("/{taskId}/return-to-hub")
    @PreAuthorize("hasAnyRole('ADMIN', 'DELIVERY_VOLUNTEER')")
    public DeliveryTaskResponse requestReturnToHub(
            @PathVariable UUID taskId,
            @Valid @RequestBody(required = false) ConfirmDeliveryRequest request,
            Authentication authentication
    ) {
        return deliveryService.requestReturnToHub(
                taskId,
                request != null ? request.confirmationNotes() : null,
                authentication.getName()
        );
    }

    @PostMapping("/{taskId}/confirm-return")
    @PreAuthorize("hasAnyRole('ADMIN', 'COLLECTION_MANAGER')")
    public DeliveryTaskResponse confirmReturnToHub(
            @PathVariable UUID taskId,
            @Valid @RequestBody(required = false) ConfirmDeliveryRequest request,
            Authentication authentication
    ) {
        return deliveryService.confirmReturnToHub(
                taskId,
                request != null ? request.confirmationNotes() : null,
                authentication.getName()
        );
    }
}
