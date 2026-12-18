package com.blanketrun;

import static org.assertj.core.api.Assertions.assertThat;

import com.blanketrun.allocation.dto.AutoAllocationResponse;
import com.blanketrun.allocation.service.AllocationService;
import com.blanketrun.collection.dto.CreateCollectionPointRequest;
import com.blanketrun.collection.service.CollectionPointService;
import com.blanketrun.delivery.dto.DeliveryTaskResponse;
import com.blanketrun.delivery.entity.DeliveryStatus;
import com.blanketrun.delivery.service.DeliveryService;
import com.blanketrun.donation.dto.CreateDonationRequest;
import com.blanketrun.donation.dto.DonationItemRequest;
import com.blanketrun.donation.service.DonationService;
import com.blanketrun.inventory.entity.ItemCondition;
import com.blanketrun.inventory.repository.InventoryStockRepository;
import com.blanketrun.request.dto.CreateShelterRequestDto;
import com.blanketrun.request.entity.RequestPriority;
import com.blanketrun.request.service.ShelterRequestService;
import com.blanketrun.shelter.dto.CreateShelterRequest;
import com.blanketrun.shelter.service.ShelterService;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ConcurrencyAndHardeningIntegrationTest {

    private static final UUID BLANKET_CAT_ID = UUID.fromString("11111111-1111-1111-1111-111111111101");

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private CollectionPointService collectionPointService;
    @Autowired
    private DonationService donationService;
    @Autowired
    private ShelterService shelterService;
    @Autowired
    private ShelterRequestService shelterRequestService;
    @Autowired
    private AllocationService allocationService;
    @Autowired
    private DeliveryService deliveryService;
    @Autowired
    private InventoryStockRepository stockRepository;

    @Test
    void concurrentAutoAllocateAndConcurrentVolunteerClaimAndUnclaim() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User admin = saveUser("conc.admin." + suffix + "@blanketrun.org", Role.ADMIN);
        User volA = saveUser("conc.vola." + suffix + "@blanketrun.org", Role.DELIVERY_VOLUNTEER);
        User volB = saveUser("conc.volb." + suffix + "@blanketrun.org", Role.DELIVERY_VOLUNTEER);

        var cp = collectionPointService.create(new CreateCollectionPointRequest(
                "Conc Hub " + suffix, "10 Main St", "Seattle", "WA", "98101", 47.6080, -122.3330, null, 500));

        donationService.recordDonation(new CreateDonationRequest(
                cp.id(), "Donor", null, null, null,
                List.of(new DonationItemRequest(BLANKET_CAT_ID, "Wool Blanket", null, ItemCondition.GOOD, 10, null))),
                admin.getEmail());

        var shelter = shelterService.create(new CreateShelterRequest(
                "Conc Shelter " + suffix, "20 Pike St", "Seattle", "WA", "98101", 47.6062, -122.3321, null, 100));

        var req1 = shelterRequestService.create(new CreateShelterRequestDto(
                shelter.id(), BLANKET_CAT_ID, 10, RequestPriority.URGENT, null, null), admin.getEmail());
        var req2 = shelterRequestService.create(new CreateShelterRequestDto(
                shelter.id(), BLANKET_CAT_ID, 10, RequestPriority.URGENT, null, null), admin.getEmail());

        // Two threads simultaneously try to allocate 10 blankets from the same 10-blanket stock
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);

        Callable<AutoAllocationResponse> task1 = () -> {
            ready.countDown();
            go.await();
            return allocationService.autoAllocate(req1.id(), 50.0, admin.getEmail());
        };
        Callable<AutoAllocationResponse> task2 = () -> {
            ready.countDown();
            go.await();
            return allocationService.autoAllocate(req2.id(), 50.0, admin.getEmail());
        };

        Future<AutoAllocationResponse> f1 = pool.submit(task1);
        Future<AutoAllocationResponse> f2 = pool.submit(task2);
        ready.await();
        go.countDown();

        int successes = 0;
        int failures = 0;
        for (Future<AutoAllocationResponse> f : List.of(f1, f2)) {
            try {
                AutoAllocationResponse res = f.get();
                assertThat(res.totalAllocatedQuantity()).isEqualTo(10);
                successes++;
            } catch (Exception ex) {
                failures++;
            }
        }
        assertThat(successes).isEqualTo(1);
        assertThat(failures).isEqualTo(1);

        var stock = stockRepository.search(cp.id(), BLANKET_CAT_ID, ItemCondition.GOOD, false,
                org.springframework.data.domain.Pageable.unpaged()).getContent().get(0);
        assertThat(stock.getAvailableQuantity()).isZero();
        assertThat(stock.getReservedQuantity()).isEqualTo(10);

        // Two volunteers simultaneously try to claim the single AVAILABLE delivery task
        var deliveries = deliveryService.list(DeliveryStatus.AVAILABLE, false, shelter.id(), cp.id(), admin.getEmail(),
                org.springframework.data.domain.Pageable.unpaged()).content();
        assertThat(deliveries).hasSize(1);
        UUID taskId = deliveries.get(0).id();

        CountDownLatch claimReady = new CountDownLatch(2);
        CountDownLatch claimGo = new CountDownLatch(1);
        Future<DeliveryTaskResponse> c1 = pool.submit(() -> {
            claimReady.countDown();
            claimGo.await();
            return deliveryService.claimTask(taskId, volA.getEmail());
        });
        Future<DeliveryTaskResponse> c2 = pool.submit(() -> {
            claimReady.countDown();
            claimGo.await();
            return deliveryService.claimTask(taskId, volB.getEmail());
        });
        claimReady.await();
        claimGo.countDown();

        int claimWins = 0;
        int claimConflicts = 0;
        String winnerEmail = null;
        for (int i = 0; i < 2; i++) {
            try {
                DeliveryTaskResponse claimed = (i == 0 ? c1 : c2).get();
                claimWins++;
                winnerEmail = (i == 0 ? volA : volB).getEmail();
                assertThat(claimed.status()).isEqualTo(DeliveryStatus.CLAIMED);
            } catch (Exception ex) {
                claimConflicts++;
            }
        }
        assertThat(claimWins).isEqualTo(1);
        assertThat(claimConflicts).isEqualTo(1);

        // Winner unclaims -> task returns to AVAILABLE
        DeliveryTaskResponse released = deliveryService.unclaimTask(taskId, winnerEmail);
        assertThat(released.status()).isEqualTo(DeliveryStatus.AVAILABLE);
        assertThat(released.volunteerId()).isNull();

        pool.shutdownNow();
    }

    private User saveUser(String email, Role role) {
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode("Password123!"));
        u.setFullName(email);
        u.setRole(role);
        u.setActive(true);
        return userRepository.save(u);
    }
}
