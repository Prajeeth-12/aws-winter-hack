package com.blanketrun.matching.service;

import com.blanketrun.common.exception.BadRequestException;
import com.blanketrun.common.exception.ResourceNotFoundException;
import com.blanketrun.matching.dto.MatchingCandidateResponse;
import com.blanketrun.matching.dto.MatchingPlanResponse;
import com.blanketrun.matching.repository.MatchingRepository;
import com.blanketrun.request.entity.RequestStatus;
import com.blanketrun.request.entity.ShelterRequest;
import com.blanketrun.request.repository.ShelterRequestRepository;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MatchingServiceImpl implements MatchingService {

    private final ShelterRequestRepository requestRepository;
    private final MatchingRepository matchingRepository;
    private final UserRepository userRepository;

    public MatchingServiceImpl(
            ShelterRequestRepository requestRepository,
            MatchingRepository matchingRepository,
            UserRepository userRepository
    ) {
        this.requestRepository = requestRepository;
        this.matchingRepository = matchingRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public MatchingPlanResponse findCandidates(UUID shelterRequestId, double maxDistanceKm, String actorEmail) {
        if (maxDistanceKm <= 0) {
            throw new BadRequestException("maxDistanceKm must be positive");
        }

        User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ShelterRequest request = requestRepository.findById(shelterRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Shelter request not found"));

        if (actor.getRole() != Role.ADMIN) {
            User shelterMgr = request.getShelter().getManager();
            if (shelterMgr == null || !shelterMgr.getId().equals(actor.getId())) {
                throw new AccessDeniedException("You are not assigned as manager of this shelter");
            }
        }

        if (request.getStatus() == RequestStatus.CANCELLED || request.getStatus() == RequestStatus.FULFILLED) {
            throw new BadRequestException("Cannot match a request with status " + request.getStatus());
        }

        int remainingNeeded = request.getRemainingQuantity();
        List<MatchingRepository.CandidateRow> rows = matchingRepository.findNearbyAllocatableStocks(
                request.getShelter().getId(),
                request.getCategory().getId(),
                maxDistanceKm
        );

        List<MatchingCandidateResponse> candidates = new ArrayList<>();
        int totalSuggested = 0;
        int stillNeeded = remainingNeeded;

        for (MatchingRepository.CandidateRow row : rows) {
            int suggested = stillNeeded > 0 ? Math.min(stillNeeded, row.availableQuantity()) : 0;
            totalSuggested += suggested;
            stillNeeded -= suggested;

            candidates.add(new MatchingCandidateResponse(
                    row.inventoryStockId(),
                    row.collectionPointId(),
                    row.collectionPointName(),
                    row.city(),
                    row.condition(),
                    row.availableQuantity(),
                    row.distanceKm(),
                    suggested
            ));
        }

        return new MatchingPlanResponse(
                request.getId(),
                request.getShelter().getId(),
                request.getShelter().getName(),
                request.getCategory().getCode(),
                request.getRequestedQuantity(),
                request.getAllocatedQuantity(),
                remainingNeeded,
                totalSuggested,
                totalSuggested >= remainingNeeded && remainingNeeded > 0,
                candidates
        );
    }
}
