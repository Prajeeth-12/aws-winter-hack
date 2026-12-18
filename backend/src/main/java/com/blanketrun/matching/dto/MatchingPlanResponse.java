package com.blanketrun.matching.dto;

import java.util.List;
import java.util.UUID;

public record MatchingPlanResponse(
        UUID shelterRequestId,
        UUID shelterId,
        String shelterName,
        String categoryCode,
        int requestedQuantity,
        int alreadyAllocatedQuantity,
        int remainingQuantity,
        int totalSuggestedQuantity,
        boolean fullySatisfiable,
        List<MatchingCandidateResponse> candidates
) {
}
