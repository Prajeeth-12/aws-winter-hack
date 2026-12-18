package com.blanketrun.allocation.service;

import com.blanketrun.allocation.dto.AllocationResponse;
import com.blanketrun.allocation.dto.AutoAllocationResponse;
import com.blanketrun.allocation.dto.ManualAllocationRequest;
import com.blanketrun.allocation.entity.AllocationStatus;
import com.blanketrun.common.dto.PageResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface AllocationService {
    AutoAllocationResponse autoAllocate(UUID shelterRequestId, double maxDistanceKm, String actorEmail);

    AllocationResponse manualAllocate(ManualAllocationRequest request, String actorEmail);

    AllocationResponse cancelAllocation(UUID allocationId, String actorEmail);

    PageResponse<AllocationResponse> list(
            UUID shelterRequestId,
            UUID collectionPointId,
            AllocationStatus status,
            Pageable pageable
    );
}
