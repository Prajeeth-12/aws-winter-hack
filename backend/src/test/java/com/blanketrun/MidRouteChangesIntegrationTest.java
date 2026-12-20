package com.blanketrun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blanketrun.allocation.entity.AllocationStatus;
import com.blanketrun.allocation.repository.AllocationRepository;
import com.blanketrun.allocation.service.AllocationService;
import com.blanketrun.collection.dto.CreateCollectionPointRequest;
import com.blanketrun.collection.service.CollectionPointService;
import com.blanketrun.common.exception.BadRequestException;
import com.blanketrun.delivery.dto.DeliveryTaskResponse;
import com.blanketrun.delivery.dto.RerouteDeliveryRequest;
import com.blanketrun.delivery.entity.DeliveryStatus;
import com.blanketrun.delivery.service.DeliveryService;
import com.blanketrun.donation.dto.CreateDonationRequest;
import com.blanketrun.donation.dto.DonationItemRequest;
import com.blanketrun.donation.service.DonationService;
import com.blanketrun.inventory.entity.InventoryEventType;
import com.blanketrun.inventory.entity.ItemCondition;
import com.blanketrun.inventory.repository.InventoryEventRepository;
import com.blanketrun.inventory.repository.InventoryStockRepository;
import com.blanketrun.request.dto.CreateShelterRequestDto;
import com.blanketrun.request.dto.ShelterRequestResponse;
import com.blanketrun.request.dto.UpdateShelterRequestDto;
import com.blanketrun.request.entity.RequestPriority;
import com.blanketrun.request.entity.RequestStatus;
import com.blanketrun.request.service.ShelterRequestService;
import com.blanketrun.shelter.dto.CreateShelterRequest;
import com.blanketrun.shelter.service.ShelterService;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MidRouteChangesIntegrationTest {

    private static final UUID BLANKET_CAT_ID = UUID.fromString("11111111-1111-1111-1111-111111111101");
    private static final UUID JACKET_CAT_ID = UUID.fromString("11111111-1111-1111-1111-111111111102");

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
    private AllocationRepository allocationRepository;
    @Autowired
    private InventoryStockRepository stockRepository;
    @Autowired
    private InventoryEventRepository eventRepository;

    @Test
    void updateShelterRequestShouldIncreaseTrimPrePickupAndRejectBelowDispatched() {
        String s = suffix();
        User admin = saveUser("mr.admin." + s + "@blanketrun.org", Role.ADMIN);
        User vol = saveUser("mr.vol." + s + "@blanketrun.org", Role.DELIVERY_VOLUNTEER);

        var cp = collectionPointService.create(new CreateCollectionPointRequest(
                "Hub " + s, "1 Main St", "TestCity1", "TC", "10001", 10.0010, 10.0010, null, 500));
        donationService.recordDonation(new CreateDonationRequest(
                cp.id(), "Donor", null, null, null,
                List.of(new DonationItemRequest(BLANKET_CAT_ID, "Blanket", null, ItemCondition.GOOD, 10, null))),
                admin.getEmail());

        var shelter = shelterService.create(new CreateShelterRequest(
                "Shelter " + s, "2 Pine St", "TestCity1", "TC", "10001", 10.0020, 10.0020, null, 100));
        var req = shelterRequestService.create(new CreateShelterRequestDto(
                shelter.id(), BLANKET_CAT_ID, 10, RequestPriority.MEDIUM, null, "Initial"), admin.getEmail());

        var auto = allocationService.autoAllocate(req.id(), 5.0, admin.getEmail());
        assertThat(auto.requestStatus()).isEqualTo(RequestStatus.FULLY_ALLOCATED);

        // Increase 10 -> 15 -> PARTIALLY_ALLOCATED
        ShelterRequestResponse grown = shelterRequestService.update(
                req.id(),
                new UpdateShelterRequestDto(15, RequestPriority.URGENT, null, "More guests arrived"),
                admin.getEmail()
        );
        assertThat(grown.requestedQuantity()).isEqualTo(15);
        assertThat(grown.allocatedQuantity()).isEqualTo(10);
        assertThat(grown.priority()).isEqualTo(RequestPriority.URGENT);
        assertThat(grown.status()).isEqualTo(RequestStatus.PARTIALLY_ALLOCATED);

        // Decrease 15 -> 6 (pre-pickup) -> auto-trims reservation from 10 to 6, releases 4 back to stock
        ShelterRequestResponse trimmed = shelterRequestService.update(
                req.id(),
                new UpdateShelterRequestDto(6, null, null, "Adjusted count"),
                admin.getEmail()
        );
        assertThat(trimmed.requestedQuantity()).isEqualTo(6);
        assertThat(trimmed.allocatedQuantity()).isEqualTo(6);
        assertThat(trimmed.status()).isEqualTo(RequestStatus.FULLY_ALLOCATED);

        var stock = stockRepository.search(cp.id(), BLANKET_CAT_ID, ItemCondition.GOOD, false, Pageable.unpaged())
                .getContent().get(0);
        assertThat(stock.getReservedQuantity()).isEqualTo(6);
        assertThat(stock.getAvailableQuantity()).isEqualTo(4);

        var alloc = allocationRepository.findById(auto.allocations().get(0).id()).orElseThrow();
        assertThat(alloc.getAllocatedQuantity()).isEqualTo(6);

        // Volunteer picks up 6 blankets -> now cannot reduce below 6
        var task = deliveryService.list(DeliveryStatus.AVAILABLE, false, shelter.id(), cp.id(), admin.getEmail(), Pageable.unpaged())
                .content().get(0);
        deliveryService.claimTask(task.id(), vol.getEmail());
        deliveryService.markPickedUp(task.id(), vol.getEmail());

        assertThatThrownBy(() -> shelterRequestService.update(
                req.id(),
                new UpdateShelterRequestDto(4, null, null, "Too late"),
                admin.getEmail()
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Reroute or return");
    }

    @Test
    void rerouteInTransitDeliveryShouldMoveAllocationWithoutChangingHubStock() {
        String s = suffix();
        User admin = saveUser("rr.admin." + s + "@blanketrun.org", Role.ADMIN);
        User vol = saveUser("rr.vol." + s + "@blanketrun.org", Role.DELIVERY_VOLUNTEER);
        User mgrA = saveUser("rr.mgra." + s + "@blanketrun.org", Role.SHELTER_MANAGER);
        User mgrB = saveUser("rr.mgrb." + s + "@blanketrun.org", Role.SHELTER_MANAGER);

        var cp = collectionPointService.create(new CreateCollectionPointRequest(
                "Hub " + s, "1 Main St", "TestCity2", "TC", "20001", 20.0010, 20.0010, null, 500));
        donationService.recordDonation(new CreateDonationRequest(
                cp.id(), "Donor", null, null, null,
                List.of(new DonationItemRequest(BLANKET_CAT_ID, "Blanket", null, ItemCondition.GOOD, 10, null))),
                admin.getEmail());

        var shelterA = shelterService.create(new CreateShelterRequest(
                "Shelter A " + s, "2 Pine St", "TestCity2", "TC", "20001", 20.0020, 20.0020, mgrA.getId(), 100));
        var shelterB = shelterService.create(new CreateShelterRequest(
                "Shelter B " + s, "99 Broadway", "TestCity2", "TC", "20002", 20.0100, 20.0100, mgrB.getId(), 100));

        var reqA = shelterRequestService.create(new CreateShelterRequestDto(
                shelterA.id(), BLANKET_CAT_ID, 10, RequestPriority.HIGH, null, null), admin.getEmail());
        var reqB = shelterRequestService.create(new CreateShelterRequestDto(
                shelterB.id(), BLANKET_CAT_ID, 12, RequestPriority.URGENT, null, null), admin.getEmail());
        var reqWrongCat = shelterRequestService.create(new CreateShelterRequestDto(
                shelterB.id(), JACKET_CAT_ID, 20, RequestPriority.LOW, null, null), admin.getEmail());
        var reqTooSmall = shelterRequestService.create(new CreateShelterRequestDto(
                shelterB.id(), BLANKET_CAT_ID, 5, RequestPriority.LOW, null, null), admin.getEmail());

        allocationService.autoAllocate(reqA.id(), 5.0, admin.getEmail());
        var task = deliveryService.list(DeliveryStatus.AVAILABLE, false, shelterA.id(), cp.id(), admin.getEmail(), Pageable.unpaged())
                .content().get(0);
        deliveryService.claimTask(task.id(), vol.getEmail());
        deliveryService.markPickedUp(task.id(), vol.getEmail());
        deliveryService.markInTransit(task.id(), vol.getEmail());

        // Reject category mismatch & insufficient remaining quantity
        assertThatThrownBy(() -> deliveryService.rerouteDelivery(
                task.id(), new RerouteDeliveryRequest(reqWrongCat.id(), "wrong"), admin.getEmail()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("category");
        assertThatThrownBy(() -> deliveryService.rerouteDelivery(
                task.id(), new RerouteDeliveryRequest(reqTooSmall.id(), "too small"), admin.getEmail()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("remaining quantity");

        // Reroute A -> B
        DeliveryTaskResponse rerouted = deliveryService.rerouteDelivery(
                task.id(),
                new RerouteDeliveryRequest(reqB.id(), "Shelter A power restored"),
                admin.getEmail()
        );
        assertThat(rerouted.shelterId()).isEqualTo(shelterB.id());
        assertThat(rerouted.shelterRequestId()).isEqualTo(reqB.id());
        assertThat(rerouted.status()).isEqualTo(DeliveryStatus.IN_TRANSIT);

        // Hub stock untouched (already dispatched = 0)
        var stock = stockRepository.search(cp.id(), BLANKET_CAT_ID, ItemCondition.GOOD, false, Pageable.unpaged())
                .getContent().get(0);
        assertThat(stock.getTotalQuantity()).isZero();
        assertThat(stock.getAvailableQuantity()).isZero();

        // Source request reopened, target request IN_DELIVERY with 10 allocated
        var updatedA = shelterRequestService.getById(reqA.id());
        assertThat(updatedA.allocatedQuantity()).isZero();
        assertThat(updatedA.status()).isEqualTo(RequestStatus.OPEN);

        var updatedB = shelterRequestService.getById(reqB.id());
        assertThat(updatedB.allocatedQuantity()).isEqualTo(10);
        assertThat(updatedB.remainingQuantity()).isEqualTo(2);
        assertThat(updatedB.status()).isEqualTo(RequestStatus.IN_DELIVERY);
    }

    @Test
    void twoStepReturnToHubShouldRestoreStockOnlyAfterHubConfirmsReceipt() {
        String s = suffix();
        User admin = saveUser("ret.admin." + s + "@blanketrun.org", Role.ADMIN);
        User cpMgr = saveUser("ret.cpmgr." + s + "@blanketrun.org", Role.COLLECTION_MANAGER);
        User vol = saveUser("ret.vol." + s + "@blanketrun.org", Role.DELIVERY_VOLUNTEER);

        var cp = collectionPointService.create(new CreateCollectionPointRequest(
                "Hub " + s, "1 Main St", "TestCity3", "TC", "30001", 30.0010, 30.0010, cpMgr.getId(), 500));
        donationService.recordDonation(new CreateDonationRequest(
                cp.id(), "Donor", null, null, null,
                List.of(new DonationItemRequest(BLANKET_CAT_ID, "Blanket", null, ItemCondition.GOOD, 10, null))),
                admin.getEmail());

        var shelter = shelterService.create(new CreateShelterRequest(
                "Shelter " + s, "2 Pine St", "TestCity3", "TC", "30001", 30.0020, 30.0020, null, 100));
        var req = shelterRequestService.create(new CreateShelterRequestDto(
                shelter.id(), BLANKET_CAT_ID, 10, RequestPriority.HIGH, null, null), admin.getEmail());

        var auto = allocationService.autoAllocate(req.id(), 5.0, admin.getEmail());
        UUID allocId = auto.allocations().get(0).id();

        var task = deliveryService.list(DeliveryStatus.AVAILABLE, false, shelter.id(), cp.id(), admin.getEmail(), Pageable.unpaged())
                .content().get(0);
        deliveryService.claimTask(task.id(), vol.getEmail());
        deliveryService.markPickedUp(task.id(), vol.getEmail());
        deliveryService.markInTransit(task.id(), vol.getEmail());

        // Step 1: Volunteer initiates return -> stock MUST STILL be 0 until hub confirms receipt
        DeliveryTaskResponse requested = deliveryService.requestReturnToHub(
                task.id(), "Shelter closed unexpectedly", vol.getEmail());
        assertThat(requested.status()).isEqualTo(DeliveryStatus.RETURN_REQUESTED);

        var stockBeforeConfirm = stockRepository.search(cp.id(), BLANKET_CAT_ID, ItemCondition.GOOD, false, Pageable.unpaged())
                .getContent().get(0);
        assertThat(stockBeforeConfirm.getTotalQuantity()).isZero();
        assertThat(stockBeforeConfirm.getAvailableQuantity()).isZero();

        // Step 2: Hub manager confirms physical return -> stock restored, allocation cancelled, request reopened
        DeliveryTaskResponse returned = deliveryService.confirmReturnToHub(
                task.id(), "Received all 10 blankets intact", cpMgr.getEmail());
        assertThat(returned.status()).isEqualTo(DeliveryStatus.RETURNED);
        assertThat(returned.returnedAt()).isNotNull();

        var stockAfterConfirm = stockRepository.search(cp.id(), BLANKET_CAT_ID, ItemCondition.GOOD, false, Pageable.unpaged())
                .getContent().get(0);
        assertThat(stockAfterConfirm.getTotalQuantity()).isEqualTo(10);
        assertThat(stockAfterConfirm.getReservedQuantity()).isZero();
        assertThat(stockAfterConfirm.getAvailableQuantity()).isEqualTo(10);

        var allocAfter = allocationRepository.findById(allocId).orElseThrow();
        assertThat(allocAfter.getStatus()).isEqualTo(AllocationStatus.CANCELLED);

        var reqAfter = shelterRequestService.getById(req.id());
        assertThat(reqAfter.allocatedQuantity()).isZero();
        assertThat(reqAfter.status()).isEqualTo(RequestStatus.OPEN);

        var events = eventRepository.findByInventoryStockIdOrderByCreatedAtDesc(
                stockAfterConfirm.getId(), Pageable.unpaged()).getContent();
        assertThat(events).anyMatch(e -> e.getEventType() == InventoryEventType.RETURNED && e.getQuantityDelta() == 10);
    }

    @Test
    void cancellingSecondAllocationShouldPreserveInDeliveryStatusWhenFirstIsDispatched() {
        String s = suffix();
        User admin = saveUser("st.admin." + s + "@blanketrun.org", Role.ADMIN);
        User vol = saveUser("st.vol." + s + "@blanketrun.org", Role.DELIVERY_VOLUNTEER);

        var cp1 = collectionPointService.create(new CreateCollectionPointRequest(
                "Hub1 " + s, "1 Main St", "TestCity4", "TC", "40001", 40.0010, 40.0010, null, 500));
        var cp2 = collectionPointService.create(new CreateCollectionPointRequest(
                "Hub2 " + s, "2 Main St", "TestCity4", "TC", "40002", 40.0020, 40.0020, null, 500));
        donationService.recordDonation(new CreateDonationRequest(
                cp1.id(), "Donor1", null, null, null,
                List.of(new DonationItemRequest(BLANKET_CAT_ID, "Blanket", null, ItemCondition.GOOD, 10, null))),
                admin.getEmail());
        donationService.recordDonation(new CreateDonationRequest(
                cp2.id(), "Donor2", null, null, null,
                List.of(new DonationItemRequest(BLANKET_CAT_ID, "Blanket", null, ItemCondition.GOOD, 10, null))),
                admin.getEmail());

        var shelter = shelterService.create(new CreateShelterRequest(
                "Shelter " + s, "3 Pine St", "TestCity4", "TC", "40001", 40.0030, 40.0030, null, 100));
        var req = shelterRequestService.create(new CreateShelterRequestDto(
                shelter.id(), BLANKET_CAT_ID, 20, RequestPriority.URGENT, null, null), admin.getEmail());

        var auto = allocationService.autoAllocate(req.id(), 5.0, admin.getEmail());
        assertThat(auto.allocations()).hasSize(2);

        UUID alloc1Id = auto.allocations().get(0).id();
        UUID alloc2Id = auto.allocations().get(1).id();

        var task1 = deliveryService.list(DeliveryStatus.AVAILABLE, false, shelter.id(),
                auto.allocations().get(0).collectionPointId(), admin.getEmail(), Pageable.unpaged()).content().get(0);
        deliveryService.claimTask(task1.id(), vol.getEmail());
        deliveryService.markPickedUp(task1.id(), vol.getEmail());

        allocationService.cancelAllocation(alloc2Id, admin.getEmail());

        var after = shelterRequestService.getById(req.id());
        assertThat(after.allocatedQuantity()).isEqualTo(10);
        assertThat(after.status()).isEqualTo(RequestStatus.IN_DELIVERY);
        assertThat(allocationRepository.findById(alloc1Id).orElseThrow().getStatus()).isEqualTo(AllocationStatus.DISPATCHED);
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

    private static String suffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
