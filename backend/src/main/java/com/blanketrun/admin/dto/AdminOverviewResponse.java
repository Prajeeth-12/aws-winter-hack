package com.blanketrun.admin.dto;

public record AdminOverviewResponse(
        long totalUsers,
        long activeCollectionPoints,
        long activeShelters,
        long openRequests,
        long partiallyAllocatedRequests,
        long availableDeliveries,
        long inTransitDeliveries,
        long confirmedDeliveries,
        long totalAllocatableUnits
) {
}
