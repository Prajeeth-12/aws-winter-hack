package com.blanketrun.matching.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.blanketrun.common.exception.BadRequestException;
import com.blanketrun.inventory.entity.ItemCategory;
import com.blanketrun.inventory.entity.ItemCondition;
import com.blanketrun.matching.dto.MatchingPlanResponse;
import com.blanketrun.matching.repository.MatchingRepository;
import com.blanketrun.matching.repository.MatchingRepository.CandidateRow;
import com.blanketrun.request.entity.RequestStatus;
import com.blanketrun.request.entity.ShelterRequest;
import com.blanketrun.request.repository.ShelterRequestRepository;
import com.blanketrun.shelter.entity.Shelter;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MatchingServiceImplTest {

    @Mock
    private ShelterRequestRepository requestRepository;
    @Mock
    private MatchingRepository matchingRepository;
    @Mock
    private UserRepository userRepository;

    private MatchingServiceImpl matchingService;
    private User admin;

    @BeforeEach
    void setUp() {
        matchingService = new MatchingServiceImpl(requestRepository, matchingRepository, userRepository);
        admin = new User();
        admin.setId(UUID.randomUUID());
        admin.setEmail("admin@blanketrun.org");
        admin.setRole(Role.ADMIN);
    }

    @Test
    void findCandidatesShouldPlanMultiPointAllocation() {
        UUID reqId = UUID.randomUUID();
        ShelterRequest req = buildRequest(25, 0, RequestStatus.OPEN);

        when(userRepository.findByEmailIgnoreCase("admin@blanketrun.org")).thenReturn(Optional.of(admin));
        when(requestRepository.findById(reqId)).thenReturn(Optional.of(req));
        when(matchingRepository.findNearbyAllocatableStocks(req.getShelter().getId(), req.getCategory().getId(), 50.0))
                .thenReturn(List.of(
                        new CandidateRow(UUID.randomUUID(), UUID.randomUUID(), "Hub A", "Seattle", ItemCondition.GOOD, 15, 2.5),
                        new CandidateRow(UUID.randomUUID(), UUID.randomUUID(), "Hub B", "Seattle", ItemCondition.GOOD, 20, 6.0)
                ));

        MatchingPlanResponse plan = matchingService.findCandidates(reqId, 50.0, "admin@blanketrun.org");

        assertThat(plan.fullySatisfiable()).isTrue();
        assertThat(plan.totalSuggestedQuantity()).isEqualTo(25);
        assertThat(plan.candidates()).hasSize(2);
        assertThat(plan.candidates().get(0).suggestedQuantity()).isEqualTo(15);
        assertThat(plan.candidates().get(1).suggestedQuantity()).isEqualTo(10);
    }

    @Test
    void findCandidatesShouldIndicatePartialFulfillmentWhenStockInsufficient() {
        UUID reqId = UUID.randomUUID();
        ShelterRequest req = buildRequest(30, 0, RequestStatus.OPEN);

        when(userRepository.findByEmailIgnoreCase("admin@blanketrun.org")).thenReturn(Optional.of(admin));
        when(requestRepository.findById(reqId)).thenReturn(Optional.of(req));
        when(matchingRepository.findNearbyAllocatableStocks(req.getShelter().getId(), req.getCategory().getId(), 50.0))
                .thenReturn(List.of(
                        new CandidateRow(UUID.randomUUID(), UUID.randomUUID(), "Hub A", "Seattle", ItemCondition.FAIR, 12, 3.0)
                ));

        MatchingPlanResponse plan = matchingService.findCandidates(reqId, 50.0, "admin@blanketrun.org");

        assertThat(plan.fullySatisfiable()).isFalse();
        assertThat(plan.totalSuggestedQuantity()).isEqualTo(12);
    }

    @Test
    void findCandidatesShouldRejectCancelledRequest() {
        UUID reqId = UUID.randomUUID();
        ShelterRequest req = buildRequest(10, 0, RequestStatus.CANCELLED);
        when(userRepository.findByEmailIgnoreCase("admin@blanketrun.org")).thenReturn(Optional.of(admin));
        when(requestRepository.findById(reqId)).thenReturn(Optional.of(req));

        assertThatThrownBy(() -> matchingService.findCandidates(reqId, 50.0, "admin@blanketrun.org"))
                .isInstanceOf(BadRequestException.class);
    }

    private ShelterRequest buildRequest(int requested, int allocated, RequestStatus status) {
        Shelter shelter = new Shelter();
        shelter.setId(UUID.randomUUID());
        shelter.setName("Hope Shelter");

        ItemCategory category = new ItemCategory();
        category.setId(UUID.randomUUID());
        category.setCode("BLANKET");

        ShelterRequest req = new ShelterRequest();
        req.setShelter(shelter);
        req.setCategory(category);
        req.setRequestedQuantity(requested);
        req.setAllocatedQuantity(allocated);
        req.setStatus(status);
        return req;
    }
}
