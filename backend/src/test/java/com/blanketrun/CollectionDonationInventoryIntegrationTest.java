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
import com.blanketrun.inventory.dto.MarkDamagedRequest;
import com.blanketrun.inventory.entity.ItemCondition;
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
class CollectionDonationInventoryIntegrationTest {

    private static final UUID BLANKET_CAT_ID = UUID.fromString("11111111-1111-1111-1111-111111111101");
    private static final UUID JACKET_CAT_ID = UUID.fromString("11111111-1111-1111-1111-111111111102");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;
    private String managerToken;
    private String volunteerToken;
    private UUID managerId;

    @BeforeEach
    void setUp() throws Exception {
        User admin = createUser("admin2@blanketrun.org", "AdminPass123!", "Admin User", Role.ADMIN);
        User manager = createUser("manager@blanketrun.org", "ManagerPass123!", "Hub Manager", Role.COLLECTION_MANAGER);
        User volunteer = createUser("vol2@blanketrun.org", "VolunteerPass123!", "Vol User", Role.DELIVERY_VOLUNTEER);
        managerId = manager.getId();

        adminToken = login(admin.getEmail(), "AdminPass123!");
        managerToken = login(manager.getEmail(), "ManagerPass123!");
        volunteerToken = login(volunteer.getEmail(), "VolunteerPass123!");
    }

    @Test
    void endToEndCollectionDonationAndInventoryAuditFlow() throws Exception {
        // Seeded item categories are available
        mockMvc.perform(get("/api/v1/item-categories")
                        .header("Authorization", "Bearer " + volunteerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));

        // Volunteer cannot create collection point
        CreateCollectionPointRequest cpReq = new CreateCollectionPointRequest(
                "Downtown Hub",
                "123 Main St",
                "Seattle",
                "WA",
                "98101",
                47.6062,
                -122.3321,
                managerId,
                500
        );

        mockMvc.perform(post("/api/v1/collection-points")
                        .header("Authorization", "Bearer " + volunteerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cpReq)))
                .andExpect(status().isForbidden());

        // Admin creates collection point with assigned manager
        MvcResult cpResult = mockMvc.perform(post("/api/v1/collection-points")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cpReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Downtown Hub"))
                .andExpect(jsonPath("$.managerId").value(managerId.toString()))
                .andReturn();

        UUID cpId = UUID.fromString(objectMapper.readTree(cpResult.getResponse().getContentAsString()).get("id").asText());

        // Manager records donation with GOOD blankets and DAMAGED jackets
        CreateDonationRequest donationReq = new CreateDonationRequest(
                cpId,
                "Kind Donor",
                "555-0199",
                "Winter drop-off",
                null,
                List.of(
                        new DonationItemRequest(BLANKET_CAT_ID, "Wool Blanket", null, ItemCondition.GOOD, 20, null),
                        new DonationItemRequest(JACKET_CAT_ID, "Torn Parka", "L", ItemCondition.DAMAGED, 4, null)
                )
        );

        mockMvc.perform(post("/api/v1/donations")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(donationReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items", hasSize(2)));

        // allocatableOnly=true excludes DAMAGED jackets
        MvcResult stockResult = mockMvc.perform(get("/api/v1/inventory")
                        .param("collectionPointId", cpId.toString())
                        .param("allocatableOnly", "true")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].categoryCode").value("BLANKET"))
                .andExpect(jsonPath("$.content[0].availableQuantity").value(20))
                .andReturn();

        String blanketStockId = objectMapper.readTree(stockResult.getResponse().getContentAsString())
                .get("content").get(0).get("id").asText();

        // Mark 3 blankets damaged
        mockMvc.perform(post("/api/v1/inventory/" + blanketStockId + "/mark-damaged")
                        .header("Authorization", "Bearer " + managerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MarkDamagedRequest(3, "Rain soak"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(17))
                .andExpect(jsonPath("$.availableQuantity").value(17));

        // Audit ledger has both DONATION_RECEIVED and MARKED_DAMAGED events
        mockMvc.perform(get("/api/v1/inventory/" + blanketStockId + "/events")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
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
