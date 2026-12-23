package com.assetmanagement;

import com.assetmanagement.entity.*;
import com.assetmanagement.enums.Role;
import com.assetmanagement.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MilitaryAssetIntegrationTest {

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

    private Base northBase;
    private Base southBase;
    private EquipmentType radioEquip;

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

        northBase = baseRepository.save(Base.builder()
                .baseCode("NLB-01").baseName("Northern Logistics Base").location("North").build());
        southBase = baseRepository.save(Base.builder()
                .baseCode("SLB-02").baseName("Southern Logistics Base").location("South").build());

        radioEquip = equipmentTypeRepository.save(EquipmentType.builder()
                .equipmentCode("COM-RAD-01").equipmentName("Field Radio").category("Communication Equipment").unitOfMeasure("Units").build());

        inventoryBalanceRepository.save(InventoryBalance.builder()
                .base(northBase).equipmentType(radioEquip).openingBalance(50).build());
        inventoryBalanceRepository.save(InventoryBalance.builder()
                .base(southBase).equipmentType(radioEquip).openingBalance(20).build());

        String encoded = passwordEncoder.encode("Demo@1234");
        userRepository.save(User.builder()
                .fullName("Admin User").email("admin@test.demo").password(encoded).role(Role.ADMIN).active(true).build());
        userRepository.save(User.builder()
                .fullName("North Commander").email("commander@test.demo").password(encoded).role(Role.BASE_COMMANDER).base(northBase).active(true).build());
        userRepository.save(User.builder()
                .fullName("North Logistics").email("logistics@test.demo").password(encoded).role(Role.LOGISTICS_OFFICER).base(northBase).active(true).build());
    }

    private String loginAndGetToken(String email) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"Demo@1234\"}";
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.path("data").path("token").asText();
    }

    @Test
    void authenticationAndUnauthorizedAccess() throws Exception {
        // Invalid password
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@test.demo\",\"password\":\"WrongPass\"}"))
                .andExpect(status().isUnauthorized());

        // Unauthenticated protected endpoint
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rbacEnforcesBaseIsolationAndRolePermissions() throws Exception {
        String commanderToken = loginAndGetToken("commander@test.demo");
        String logisticsToken = loginAndGetToken("logistics@test.demo");

        // Base Commander cannot access Southern Base inventory
        mockMvc.perform(get("/api/inventory/" + southBase.getId())
                        .header("Authorization", "Bearer " + commanderToken))
                .andExpect(status().isForbidden());

        // Logistics Officer cannot access User Management or Audit Logs
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + logisticsToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/audit-logs")
                        .header("Authorization", "Bearer " + logisticsToken))
                .andExpect(status().isForbidden());

        // Logistics Officer cannot record assignments
        String assignBody = String.format(
                "{\"baseId\":%d,\"equipmentTypeId\":%d,\"personnelName\":\"Sgt. Test\",\"quantity\":2,\"assignmentDate\":\"%s\"}",
                northBase.getId(), radioEquip.getId(), LocalDate.now()
        );
        mockMvc.perform(post("/api/assignments")
                        .header("Authorization", "Bearer " + logisticsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignBody))
                .andExpect(status().isForbidden());
    }

    @Test
    void purchaseTransferAssignmentAndExpenditureAccountingWorkflow() throws Exception {
        String adminToken = loginAndGetToken("admin@test.demo");
        String logisticsToken = loginAndGetToken("logistics@test.demo");
        String commanderToken = loginAndGetToken("commander@test.demo");

        // 1. Purchase +10 at North Base (50 -> 60)
        String purchaseBody = String.format(
                "{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":10,\"purchaseDate\":\"%s\",\"supplierName\":\"SignalCorp\"}",
                northBase.getId(), radioEquip.getId(), LocalDate.now()
        );
        mockMvc.perform(post("/api/purchases")
                        .header("Authorization", "Bearer " + logisticsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(purchaseBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.quantity").value(10));

        // 2. Reject same-base transfer
        String sameBaseTransfer = String.format(
                "{\"sourceBaseId\":%d,\"destinationBaseId\":%d,\"equipmentTypeId\":%d,\"quantity\":5}",
                northBase.getId(), northBase.getId(), radioEquip.getId()
        );
        mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + logisticsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sameBaseTransfer))
                .andExpect(status().isBadRequest());

        // 3. Reject transfer exceeding available inventory
        String excessiveTransfer = String.format(
                "{\"sourceBaseId\":%d,\"destinationBaseId\":%d,\"equipmentTypeId\":%d,\"quantity\":500}",
                northBase.getId(), southBase.getId(), radioEquip.getId()
        );
        mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + logisticsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(excessiveTransfer))
                .andExpect(status().isBadRequest());

        // 4. Initiate valid transfer of 15 units North -> South (PENDING)
        String validTransfer = String.format(
                "{\"sourceBaseId\":%d,\"destinationBaseId\":%d,\"equipmentTypeId\":%d,\"quantity\":15}",
                northBase.getId(), southBase.getId(), radioEquip.getId()
        );
        MvcResult trfResult = mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + logisticsToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validTransfer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();
        long transferId = objectMapper.readTree(trfResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Pending transfer must NOT alter North closing balance (still 60)
        mockMvc.perform(get("/api/inventory/" + northBase.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].closingBalance").value(60));

        // 5. Approve and Complete transfer (North: 60 -> 45, South: 20 -> 35)
        mockMvc.perform(put("/api/transfers/" + transferId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        mockMvc.perform(put("/api/transfers/" + transferId + "/complete")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // Duplicate completion must be prevented
        mockMvc.perform(put("/api/transfers/" + transferId + "/complete")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // 6. Assign 12 units at North Base (does NOT subtract from closing balance 45, assignable = 33)
        String assignBody = String.format(
                "{\"baseId\":%d,\"equipmentTypeId\":%d,\"personnelName\":\"Lt. Priya\",\"quantity\":12,\"assignmentDate\":\"%s\"}",
                northBase.getId(), radioEquip.getId(), LocalDate.now()
        );
        mockMvc.perform(post("/api/assignments")
                        .header("Authorization", "Bearer " + commanderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignBody))
                .andExpect(status().isCreated());

        // 7. Record expenditure of 5 units at North Base (closing balance: 45 -> 40)
        String expBody = String.format(
                "{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":5,\"expenditureDate\":\"%s\",\"reason\":\"Field test\"}",
                northBase.getId(), radioEquip.getId(), LocalDate.now()
        );
        mockMvc.perform(post("/api/expenditures")
                        .header("Authorization", "Bearer " + commanderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expBody))
                .andExpect(status().isCreated());

        // Verify final North Base balances
        mockMvc.perform(get("/api/inventory/" + northBase.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].openingBalance").value(50))
                .andExpect(jsonPath("$.data[0].purchases").value(10))
                .andExpect(jsonPath("$.data[0].transferOut").value(15))
                .andExpect(jsonPath("$.data[0].netMovement").value(-5))
                .andExpect(jsonPath("$.data[0].assigned").value(12))
                .andExpect(jsonPath("$.data[0].expended").value(5))
                .andExpect(jsonPath("$.data[0].closingBalance").value(40))
                .andExpect(jsonPath("$.data[0].availableToAssign").value(28));

        // Verify South Base closing balance = 35
        mockMvc.perform(get("/api/inventory/" + southBase.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].transferIn").value(15))
                .andExpect(jsonPath("$.data[0].closingBalance").value(35));

        // Verify audit logs recorded
        mockMvc.perform(get("/api/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", greaterThanOrEqualTo(6)));
    }

    @Test
    void roleConstraintsEmailFormatAndBasePersonnelList() throws Exception {
        String adminToken = loginAndGetToken("admin@test.demo");
        String commanderToken = loginAndGetToken("commander@test.demo");

        // 1. Reject creating a second ADMIN
        String secondAdmin = "{\"fullName\":\"Admin 2\",\"email\":\"admin@assetmanager.demo\",\"password\":\"Demo@1234\",\"role\":\"ADMIN\"}";
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondAdmin))
                .andExpect(status().isBadRequest());

        // 2. Reject creating a second BASE_COMMANDER for Northern Base
        String secondCommander = String.format(
                "{\"fullName\":\"Cmd 2\",\"email\":\"commander.northern2@assetmanager.demo\",\"password\":\"Demo@1234\",\"role\":\"BASE_COMMANDER\",\"baseId\":%d}",
                northBase.getId()
        );
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondCommander))
                .andExpect(status().isBadRequest());

        // 3. Reject invalid officer email format
        String badOfficerEmail = String.format(
                "{\"fullName\":\"Officer Bob\",\"email\":\"bob@other.com\",\"password\":\"Demo@1234\",\"role\":\"LOGISTICS_OFFICER\",\"baseId\":%d}",
                northBase.getId()
        );
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badOfficerEmail))
                .andExpect(status().isBadRequest());

        // 4. Accept valid officer email format: officer-<name>.<base>@assetmanager.demo
        String validOfficer = String.format(
                "{\"fullName\":\"Officer Bob\",\"email\":\"officer-bob.northern@assetmanager.demo\",\"password\":\"Demo@1234\",\"role\":\"LOGISTICS_OFFICER\",\"baseId\":%d}",
                northBase.getId()
        );
        mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validOfficer))
                .andExpect(status().isCreated());

        // 5. Base Commander can fetch personnel for their own base
        mockMvc.perform(get("/api/users/by-base?baseId=" + northBase.getId())
                        .header("Authorization", "Bearer " + commanderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(3)));
    }
}
