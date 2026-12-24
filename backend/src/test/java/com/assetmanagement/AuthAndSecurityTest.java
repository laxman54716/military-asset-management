package com.assetmanagement;

import com.assetmanagement.entity.*;
import com.assetmanagement.enums.Role;
import com.assetmanagement.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private PasswordEncoder passwordEncoder;

    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private ExpenditureRepository expenditureRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private TransferRepository transferRepository;
    @Autowired private PurchaseRepository purchaseRepository;
    @Autowired private InventoryBalanceRepository inventoryBalanceRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EquipmentTypeRepository equipmentTypeRepository;
    @Autowired private BaseRepository baseRepository;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private Base northBase;
    private Base southBase;
    private EquipmentType radioEquip;
    private User adminUser;
    private User commanderNorth;
    private User officerNorth;
    private User inactiveUser;

    @BeforeEach
    void setUp() {
        auditLogRepository.deleteAll();
        expenditureRepository.deleteAll();
        assignmentRepository.deleteAll();
        transferRepository.deleteAll();
        purchaseRepository.deleteAll();
        inventoryBalanceRepository.deleteAll();
        userRepository.deleteAll();
        equipmentTypeRepository.deleteAll();
        baseRepository.deleteAll();

        northBase = baseRepository.save(Base.builder().baseCode("NLB-01").baseName("Northern Logistics Base").location("North").build());
        southBase = baseRepository.save(Base.builder().baseCode("SLB-02").baseName("Southern Logistics Base").location("South").build());
        radioEquip = equipmentTypeRepository.save(EquipmentType.builder()
                .equipmentCode("COM-RAD-01").equipmentName("Field Radio").category("Communication Equipment").unitOfMeasure("Units").build());

        inventoryBalanceRepository.save(InventoryBalance.builder().base(northBase).equipmentType(radioEquip).openingBalance(50).build());
        inventoryBalanceRepository.save(InventoryBalance.builder().base(southBase).equipmentType(radioEquip).openingBalance(30).build());

        String encoded = passwordEncoder.encode("Demo@1234");
        adminUser = userRepository.save(User.builder().fullName("Admin").email("admin@assetmanager.demo").password(encoded).role(Role.ADMIN).active(true).build());
        commanderNorth = userRepository.save(User.builder().fullName("Commander N").email("commander.northern@assetmanager.demo").password(encoded).role(Role.BASE_COMMANDER).base(northBase).active(true).build());
        officerNorth = userRepository.save(User.builder().fullName("Officer N").email("officer-verma.northern@assetmanager.demo").password(encoded).role(Role.LOGISTICS_OFFICER).base(northBase).active(true).build());
        inactiveUser = userRepository.save(User.builder().fullName("Inactive").email("officer-inactive.northern@assetmanager.demo").password(encoded).role(Role.LOGISTICS_OFFICER).base(northBase).active(false).build());
    }

    private String login(String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Demo@1234\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void authValidationNegativeAndJwtIntegrityTests() throws Exception {
        // JwtService fails fast if JWT_SECRET is missing or < 32 bytes
        com.assetmanagement.security.JwtService invalidJwt = new com.assetmanagement.security.JwtService();
        org.springframework.test.util.ReflectionTestUtils.setField(invalidJwt, "jwtSecret", "short");
        assertThrows(IllegalStateException.class, () ->
                org.springframework.test.util.ReflectionTestUtils.invokeMethod(invalidJwt, "validateSecret"));

        // Password stored as BCrypt, never plaintext
        assertTrue(adminUser.getPassword().startsWith("$2"));
        assertNotEquals("Demo@1234", adminUser.getPassword());

        // Empty & malformed login payloads
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"not-an-email\",\"password\":\"Demo@1234\"}"))
                .andExpect(status().isBadRequest());

        // Nonexistent user & wrong password
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"ghost@assetmanager.demo\",\"password\":\"Demo@1234\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"admin@assetmanager.demo\",\"password\":\"WrongPass\"}"))
                .andExpect(status().isUnauthorized());

        // Inactive user cannot login (DEF-02 fixed: 403 Forbidden)
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"officer-inactive.northern@assetmanager.demo\",\"password\":\"Demo@1234\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Account is inactive. Contact an Administrator."));

        // /api/auth/me returns current user without password field
        String adminToken = login("admin@assetmanager.demo");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("admin@assetmanager.demo"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        // Server-side logout blacklists token immediately (DEF-05 fixed)
        String cmdToken = login("commander.northern@assetmanager.demo");
        mockMvc.perform(post("/api/auth/logout").header("Authorization", "Bearer " + cmdToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + cmdToken))
                .andExpect(status().isForbidden());

        // Missing, malformed, wrong-signature, expired JWTs
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer invalid.jwt.token")).andExpect(status().isForbidden());

        String wrongKeyToken = Jwts.builder()
                .subject("admin@assetmanager.demo")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(Keys.hmacShaKeyFor("DifferentSecretKeyForTestingInvalidSignature2026LongEnough!".getBytes(StandardCharsets.UTF_8)))
                .compact();
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + wrongKeyToken)).andExpect(status().isForbidden());

        String expiredToken = Jwts.builder()
                .subject("admin@assetmanager.demo")
                .issuedAt(new Date(System.currentTimeMillis() - 120000))
                .expiration(new Date(System.currentTimeMillis() - 60000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + expiredToken)).andExpect(status().isForbidden());
    }

    @Test
    void inactiveUserAndRoleChangeRestrictExistingJwtImmediately() throws Exception {
        String officerToken = login("officer-verma.northern@assetmanager.demo");
        mockMvc.perform(get("/api/inventory").header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk());

        // Deactivate officer in DB -> existing JWT must be rejected immediately
        officerNorth.setActive(false);
        userRepository.save(officerNorth);

        mockMvc.perform(get("/api/inventory").header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isForbidden());

        // Reactivate as BASE_COMMANDER -> cannot create purchases anymore
        officerNorth.setActive(true);
        officerNorth.setRole(Role.BASE_COMMANDER);
        userRepository.save(officerNorth);

        String purchaseJson = String.format(
                "{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":1,\"purchaseDate\":\"%s\",\"supplierName\":\"Test\"}",
                northBase.getId(), radioEquip.getId(), LocalDate.now()
        );
        mockMvc.perform(post("/api/purchases")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(purchaseJson))
                .andExpect(status().isForbidden());
    }

    @Test
    void fullRbacMatrixAndIdorCrossBaseIsolation() throws Exception {
        String adminToken = login("admin@assetmanager.demo");
        String cmdToken = login("commander.northern@assetmanager.demo");
        String logToken = login("officer-verma.northern@assetmanager.demo");

        // Admin can access all bases, create bases, create equipment, view users & audit logs
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/audit-logs").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(get("/api/inventory/" + southBase.getId()).header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk());

        // Commander cannot manage users, create bases, create equipment, create purchases, or access South Base (IDOR)
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + cmdToken)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/bases").header("Authorization", "Bearer " + cmdToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"baseCode\":\"NEW-01\",\"baseName\":\"New\",\"location\":\"Loc\"}")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/equipment-types").header("Authorization", "Bearer " + cmdToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"equipmentCode\":\"EQ-99\",\"equipmentName\":\"Test\",\"category\":\"General\"}")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/inventory/" + southBase.getId()).header("Authorization", "Bearer " + cmdToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/bases/" + southBase.getId()).header("Authorization", "Bearer " + cmdToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit-logs?baseId=" + southBase.getId()).header("Authorization", "Bearer " + cmdToken)).andExpect(status().isForbidden());

        String southPurchase = String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":5,\"purchaseDate\":\"%s\",\"supplierName\":\"Sup\"}",
                southBase.getId(), radioEquip.getId(), LocalDate.now());
        mockMvc.perform(post("/api/purchases").header("Authorization", "Bearer " + logToken)
                .contentType(MediaType.APPLICATION_JSON).content(southPurchase)).andExpect(status().isForbidden());

        // Logistics Officer cannot access assignments, expenditures, audit logs, users, or base-personnel (DEF-04 fixed)
        mockMvc.perform(get("/api/assignments").header("Authorization", "Bearer " + logToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/expenditures").header("Authorization", "Bearer " + logToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/users/by-base?baseId=" + northBase.getId()).header("Authorization", "Bearer " + logToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/audit-logs").header("Authorization", "Bearer " + logToken)).andExpect(status().isForbidden());

        String expJson = String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":1,\"expenditureDate\":\"%s\",\"reason\":\"Test\"}",
                northBase.getId(), radioEquip.getId(), LocalDate.now());
        mockMvc.perform(post("/api/expenditures").header("Authorization", "Bearer " + logToken)
                .contentType(MediaType.APPLICATION_JSON).content(expJson)).andExpect(status().isForbidden());
    }

    @Test
    void sqlInjectionXssAndErrorSanitizationCheck() throws Exception {
        String adminToken = login("admin@assetmanager.demo");

        // SQLi attempt in login email
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"' OR '1'='1\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest());

        // Malformed JSON returns 400 and does not leak stack traces or SQL (DEF-03 fixed)
        MvcResult badJson = mockMvc.perform(post("/api/purchases")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andReturn();
        String body = badJson.getResponse().getContentAsString();
        assertFalse(body.contains("java.lang") || body.contains("SELECT ") || body.contains("Exception"));
    }
}
