package com.blanketrun.allocation.dto;

import com.blanketrun.request.entity.RequestStatus;
import java.util.List;
import java.util.UUID;

public record AutoAllocationResponse(
        UUID shelterRequestId,
        int requestedQuantity,
        int totalAllocatedQuantity,
        int remainingQuantity,
        RequestStatus requestStatus,
        List<AllocationResponse> allocations
) {
}
