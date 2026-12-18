package com.blanketrun.matching.service;

import com.blanketrun.matching.dto.MatchingPlanResponse;
import java.util.UUID;

public interface MatchingService {
    MatchingPlanResponse findCandidates(UUID shelterRequestId, double maxDistanceKm, String actorEmail);
}
