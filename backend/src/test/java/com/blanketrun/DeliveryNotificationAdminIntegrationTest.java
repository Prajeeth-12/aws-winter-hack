package com.blanketrun;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.blanketrun.auth.dto.LoginRequest;
import com.blanketrun.collection.dto.CreateCollectionPointRequest;
import com.blanketrun.delivery.dto.ConfirmDeliveryRequest;
import com.blanketrun.donation.dto.CreateDonationRequest;
import com.blanketrun.donation.dto.DonationItemRequest;
import com.blanketrun.inventory.entity.ItemCondition;
import com.blanketrun.request.dto.CreateShelterRequestDto;
import com.blanketrun.request.entity.RequestPriority;
import com.blanketrun.shelter.dto.CreateShelterRequest;
import com.blanketrun.user.entity.Role;
import com.blanketrun.user.entity.User;
import com.blanketrun.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DeliveryNotificationAdminIntegrationTest {

    private static final UUID BLANKET_CAT_ID = UUID.fromString("11111111-1111-1111-1111-111111111101");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String shelterMgrToken;
    private String vol1Token;
    private String vol2Token;
    private UUID shelterMgrId;

    @BeforeEach
    void setUp() throws Exception {
        User admin = createUser("admin4@blanketrun.org", "AdminPass123!", "Admin 4", Role.ADMIN);
        User shelterMgr = createUser("sm4@blanketrun.org", "ShelterPass123!", "Shelter Mgr 4", Role.SHELTER_MANAGER);
        User vol1 = createUser("vol4a@blanketrun.org", "VolPass123!", "Volunteer One", Role.DELIVERY_VOLUNTEER);
        User vol2 = createUser("vol4b@blanketrun.org", "VolPass123!", "Volunteer Two", Role.DELIVERY_VOLUNTEER);
        shelterMgrId = shelterMgr.getId();

        adminToken = login(admin.getEmail(), "AdminPass123!");
        shelterMgrToken = login(shelterMgr.getEmail(), "ShelterPass123!");
        vol1Token = login(vol1.getEmail(), "VolPass123!");
        vol2Token = login(vol2.getEmail(), "VolPass123!");
    }

    @Test
    void fullDeliveryLifecycleAtomicClaimNotificationAndAdminOverview() throws Exception {
        // Setup hub, donation (10 blankets), shelter, request (10 blankets), auto-allocate
        MvcResult cpRes = mockMvc.perform(post("/api/v1/collection-points")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCollectionPointRequest(
                                "Hub 4", "100 Ave", "Seattle", "WA", "98101", 47.6080, -122.3330, null, 500))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID cpId = UUID.fromString(objectMapper.readTree(cpRes.getResponse().getContentAsString()).get("id").asText());

        mockMvc.perform(post("/api/v1/donations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateDonationRequest(
                                cpId, "Donor", null, null, null,
                                List.of(new DonationItemRequest(BLANKET_CAT_ID, "Wool Blanket", null, ItemCondition.GOOD, 10, null))))))
                .andExpect(status().isCreated());

        MvcResult shelterRes = mockMvc.perform(post("/api/v1/shelters")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateShelterRequest(
                                "Shelter 4", "500 Pike St", "Seattle", "WA", "98101",
                                47.6062, -122.3321, shelterMgrId, 100))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID shelterId = UUID.fromString(objectMapper.readTree(shelterRes.getResponse().getContentAsString()).get("id").asText());

        MvcResult reqRes = mockMvc.perform(post("/api/v1/shelter-requests")
                        .header("Authorization", "Bearer " + shelterMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateShelterRequestDto(
                                shelterId, BLANKET_CAT_ID, 10, RequestPriority.HIGH, null, "Urgent"))))
                .andExpect(status().isCreated())
                .andReturn();
        String requestId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/allocations/requests/" + requestId + "/auto-allocate")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isCreated());

        // Delivery task is automatically AVAILABLE
        MvcResult listRes = mockMvc.perform(get("/api/v1/deliveries")
                        .param("status", "AVAILABLE")
                        .param("shelterId", shelterId.toString())
                        .header("Authorization", "Bearer " + vol1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andReturn();
        String taskId = objectMapper.readTree(listRes.getResponse().getContentAsString())
                .get("content").get(0).get("id").asText();

        // Volunteer 1 claims atomically
        mockMvc.perform(post("/api/v1/deliveries/" + taskId + "/claim")
                        .header("Authorization", "Bearer " + vol1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLAIMED"));

        // Volunteer 2 cannot claim the same task (409 Conflict)
        mockMvc.perform(post("/api/v1/deliveries/" + taskId + "/claim")
                        .header("Authorization", "Bearer " + vol2Token))
                .andExpect(status().isConflict());

        // Pickup -> In-Transit -> Deliver
        mockMvc.perform(post("/api/v1/deliveries/" + taskId + "/pickup")
                        .header("Authorization", "Bearer " + vol1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PICKED_UP"));

        mockMvc.perform(post("/api/v1/deliveries/" + taskId + "/in-transit")
                        .header("Authorization", "Bearer " + vol1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"));

        mockMvc.perform(post("/api/v1/deliveries/" + taskId + "/deliver")
                        .header("Authorization", "Bearer " + vol1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        // Shelter manager receives notification
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + shelterMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // Shelter manager confirms delivery -> request becomes FULFILLED
        mockMvc.perform(post("/api/v1/deliveries/" + taskId + "/confirm")
                        .header("Authorization", "Bearer " + shelterMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ConfirmDeliveryRequest("Received in good order"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(get("/api/v1/shelter-requests/" + requestId)
                        .header("Authorization", "Bearer " + shelterMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FULFILLED"));

        // Volunteer receives confirmation notification
        mockMvc.perform(get("/api/v1/notifications")
                        .param("unreadOnly", "true")
                        .header("Authorization", "Bearer " + vol1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].type").value("DELIVERY_CONFIRMED"));

        // Admin overview succeeds for ADMIN, forbidden for volunteer
        mockMvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + vol1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedDeliveries").value(1));
    }

    private User createUser(String email, String rawPassword, String name, Role role) {
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setFullName(name);
        u.setRole(role);
        u.setActive(true);
        return userRepository.save(u);
    }

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
