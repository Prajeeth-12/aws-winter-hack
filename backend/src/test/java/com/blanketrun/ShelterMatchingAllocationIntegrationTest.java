package com.blanketrun;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.blanketrun.auth.dto.LoginRequest;
import com.blanketrun.collection.dto.CreateCollectionPointRequest;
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
class ShelterMatchingAllocationIntegrationTest {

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
    private UUID shelterMgrId;

    @BeforeEach
    void setUp() throws Exception {
        User admin = createUser("admin3@blanketrun.org", "AdminPass123!", "Admin 3", Role.ADMIN);
        User shelterMgr = createUser("sheltermgr@blanketrun.org", "ShelterPass123!", "Shelter Mgr", Role.SHELTER_MANAGER);
        shelterMgrId = shelterMgr.getId();

        adminToken = login(admin.getEmail(), "AdminPass123!");
        shelterMgrToken = login(shelterMgr.getEmail(), "ShelterPass123!");
    }

    @Test
    void multiPointMatchingAutoAllocateAndCancelFlow() throws Exception {
        // Near Hub (~1 km from shelter) and Far Hub (~10 km from shelter)
        UUID nearHubId = createCollectionPoint("Near Hub", 47.6080, -122.3330);
        UUID farHubId = createCollectionPoint("Far Hub", 47.6900, -122.3321);

        // Near Hub gets 10 GOOD + 5 DAMAGED blankets; Far Hub gets 15 GOOD blankets
        recordDonation(nearHubId, List.of(
                new DonationItemRequest(BLANKET_CAT_ID, "Wool Blanket", null, ItemCondition.GOOD, 10, null),
                new DonationItemRequest(BLANKET_CAT_ID, "Torn Blanket", null, ItemCondition.DAMAGED, 5, null)
        ));
        recordDonation(farHubId, List.of(
                new DonationItemRequest(BLANKET_CAT_ID, "Fleece Blanket", null, ItemCondition.GOOD, 15, null)
        ));

        // Create Shelter
        MvcResult shelterRes = mockMvc.perform(post("/api/v1/shelters")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateShelterRequest(
                                "Winter Haven", "500 Pike St", "Seattle", "WA", "98101",
                                47.6062, -122.3321, shelterMgrId, 120))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID shelterId = UUID.fromString(objectMapper.readTree(shelterRes.getResponse().getContentAsString()).get("id").asText());

        // Shelter manager requests 20 blankets
        MvcResult reqRes = mockMvc.perform(post("/api/v1/shelter-requests")
                        .header("Authorization", "Bearer " + shelterMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateShelterRequestDto(
                                shelterId, BLANKET_CAT_ID, 20, RequestPriority.URGENT, null, "Cold wave"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        String requestId = objectMapper.readTree(reqRes.getResponse().getContentAsString()).get("id").asText();

        // Matching returns Near Hub first (10) and Far Hub second (10), excluding DAMAGED
        mockMvc.perform(get("/api/v1/matching/requests/" + requestId + "/candidates")
                        .param("maxDistanceKm", "25")
                        .header("Authorization", "Bearer " + shelterMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullySatisfiable").value(true))
                .andExpect(jsonPath("$.totalSuggestedQuantity").value(20))
                .andExpect(jsonPath("$.candidates", hasSize(2)))
                .andExpect(jsonPath("$.candidates[0].collectionPointName").value("Near Hub"))
                .andExpect(jsonPath("$.candidates[0].suggestedQuantity").value(10))
                .andExpect(jsonPath("$.candidates[1].collectionPointName").value("Far Hub"))
                .andExpect(jsonPath("$.candidates[1].suggestedQuantity").value(10));

        // Auto-allocate reserves stock across both hubs
        MvcResult allocRes = mockMvc.perform(post("/api/v1/allocations/requests/" + requestId + "/auto-allocate")
                        .param("maxDistanceKm", "25")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestStatus").value("FULLY_ALLOCATED"))
                .andExpect(jsonPath("$.totalAllocatedQuantity").value(20))
                .andExpect(jsonPath("$.allocations", hasSize(2)))
                .andReturn();

        String firstAllocationId = objectMapper.readTree(allocRes.getResponse().getContentAsString())
                .get("allocations").get(0).get("id").asText();

        // Near Hub available quantity is now 0
        mockMvc.perform(get("/api/v1/inventory")
                        .param("collectionPointId", nearHubId.toString())
                        .param("allocatableOnly", "true")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // Cancel first allocation -> releases 10 blankets back and marks request PARTIALLY_ALLOCATED
        mockMvc.perform(post("/api/v1/allocations/" + firstAllocationId + "/cancel")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/shelter-requests/" + requestId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_ALLOCATED"))
                .andExpect(jsonPath("$.allocatedQuantity").value(10))
                .andExpect(jsonPath("$.remainingQuantity").value(10));
    }

    private UUID createCollectionPoint(String name, double lat, double lon) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/collection-points")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateCollectionPointRequest(
                                name, "100 Ave", "Seattle", "WA", "98101", lat, lon, null, 500))))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText());
    }

    private void recordDonation(UUID cpId, List<DonationItemRequest> items) throws Exception {
        mockMvc.perform(post("/api/v1/donations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateDonationRequest(
                                cpId, "Donor", null, null, null, items))))
                .andExpect(status().isCreated());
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
