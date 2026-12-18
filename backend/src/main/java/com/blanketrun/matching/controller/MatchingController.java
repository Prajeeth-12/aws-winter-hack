package com.blanketrun.matching.controller;

import com.blanketrun.matching.dto.MatchingPlanResponse;
import com.blanketrun.matching.service.MatchingService;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/matching")
public class MatchingController {

    private final MatchingService matchingService;

    public MatchingController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @GetMapping("/requests/{requestId}/candidates")
    @PreAuthorize("hasAnyRole('ADMIN', 'SHELTER_MANAGER')")
    public MatchingPlanResponse findCandidates(
            @PathVariable UUID requestId,
            @RequestParam(defaultValue = "50.0") double maxDistanceKm,
            Authentication authentication
    ) {
        return matchingService.findCandidates(requestId, maxDistanceKm, authentication.getName());
    }
}
