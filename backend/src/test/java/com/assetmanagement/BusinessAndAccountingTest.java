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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BusinessAndAccountingTest {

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

    private Base baseA;
    private Base baseB;
    private EquipmentType equip1;
    private User admin;
    private User cmdA;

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

        baseA = baseRepository.save(Base.builder().baseCode("BA-01").baseName("Alpha Base").location("Sector A").build());
        baseB = baseRepository.save(Base.builder().baseCode("BB-02").baseName("Bravo Base").location("Sector B").build());
        equip1 = equipmentTypeRepository.save(EquipmentType.builder()
                .equipmentCode("EQ-01").equipmentName("Utility Vehicle").category("Vehicles").unitOfMeasure("Vehicles").build());

        inventoryBalanceRepository.save(InventoryBalance.builder().base(baseA).equipmentType(equip1).openingBalance(100).build());
        inventoryBalanceRepository.save(InventoryBalance.builder().base(baseB).equipmentType(equip1).openingBalance(40).build());

        String enc = passwordEncoder.encode("Demo@1234");
        admin = userRepository.save(User.builder().fullName("Admin").email("admin@assetmanager.demo").password(enc).role(Role.ADMIN).active(true).build());
        cmdA = userRepository.save(User.builder().fullName("Cmd Alpha").email("commander.alpha@assetmanager.demo").password(enc).role(Role.BASE_COMMANDER).base(baseA).active(true).build());
    }

    private String login(String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"Demo@1234\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    @Test
    void baseAndEquipmentDuplicateValidation() throws Exception {
        String adminToken = login("admin@assetmanager.demo");

        // Duplicate baseCode
        mockMvc.perform(post("/api/bases").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"baseCode\":\"BA-01\",\"baseName\":\"Dup\",\"location\":\"Loc\"}")).andExpect(status().isBadRequest());

        // Valid new base
        mockMvc.perform(post("/api/bases").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"baseCode\":\"BC-03\",\"baseName\":\"Charlie Base\",\"location\":\"Sector C\"}")).andExpect(status().isCreated());

        // Duplicate equipmentCode
        mockMvc.perform(post("/api/equipment-types").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"equipmentCode\":\"EQ-01\",\"equipmentName\":\"Dup\",\"category\":\"Vehicles\"}")).andExpect(status().isBadRequest());

        // Valid new equipment
        mockMvc.perform(post("/api/equipment-types").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"equipmentCode\":\"EQ-02\",\"equipmentName\":\"Radio\",\"category\":\"Communication Equipment\"}")).andExpect(status().isCreated());
    }

    @Test
    void transferLifecycleEdgeCasesPendingApprovedCancelledDoNotAffectBalance() throws Exception {
        String adminToken = login("admin@assetmanager.demo");

        // Create 3 transfers A -> B (qty 10 each)
        String trfPayload = String.format("{\"sourceBaseId\":%d,\"destinationBaseId\":%d,\"equipmentTypeId\":%d,\"quantity\":10}",
                baseA.getId(), baseB.getId(), equip1.getId());

        long trfPending = objectMapper.readTree(mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(trfPayload))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();

        long trfApproved = objectMapper.readTree(mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(trfPayload))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();
        mockMvc.perform(put("/api/transfers/" + trfApproved + "/approve").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        long trfCancelled = objectMapper.readTree(mockMvc.perform(post("/api/transfers")
                        .header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(trfPayload))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();
        mockMvc.perform(put("/api/transfers/" + trfCancelled + "/cancel").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Duplicate approve, complete cancelled, duplicate cancel -> 400
        mockMvc.perform(put("/api/transfers/" + trfApproved + "/approve").header("Authorization", "Bearer " + adminToken)).andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/transfers/" + trfCancelled + "/complete").header("Authorization", "Bearer " + adminToken)).andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/transfers/" + trfCancelled + "/cancel").header("Authorization", "Bearer " + adminToken)).andExpect(status().isBadRequest());

        // None of PENDING, APPROVED, CANCELLED should change Alpha (100) or Bravo (40)
        mockMvc.perform(get("/api/inventory/" + baseA.getId()).header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.data[0].closingBalance").value(100));
        mockMvc.perform(get("/api/inventory/" + baseB.getId()).header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.data[0].closingBalance").value(40));

        // PENDING transfer CANNOT be completed without ADMIN approval (400)
        mockMvc.perform(put("/api/transfers/" + trfPending + "/complete").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Complete APPROVED transfer (trfApproved) -> moves 10 units (Alpha 90, Bravo 50)
        mockMvc.perform(put("/api/transfers/" + trfApproved + "/complete").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("COMPLETED"));
        // Cannot cancel completed transfer or complete again
        mockMvc.perform(put("/api/transfers/" + trfApproved + "/cancel").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/transfers/" + trfApproved + "/complete").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/inventory/" + baseA.getId()).header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.data[0].closingBalance").value(90));
        mockMvc.perform(get("/api/inventory/" + baseB.getId()).header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.data[0].closingBalance").value(50));
    }

    @Test
    void periodAccountingMathWithPriorAndCurrentTransactionsAndAssignmentReturn() throws Exception {
        String adminToken = login("admin@assetmanager.demo");
        LocalDate today = LocalDate.now();
        LocalDate priorDate = today.minusDays(20);

        // Prior period (20 days ago): +25 purchase, -10 expenditure => Period Opening should be 100 + 25 - 10 = 115
        purchaseRepository.save(Purchase.builder()
                .purchaseReference("PUR-PRIOR-1").base(baseA).equipmentType(equip1).quantity(25)
                .purchaseDate(priorDate).supplierName("PriorSup").createdBy(admin).build());
        expenditureRepository.save(Expenditure.builder()
                .expenditureReference("EXP-PRIOR-1").base(baseA).equipmentType(equip1).quantity(10)
                .expenditureDate(priorDate).reason("Prior drill").recordedBy(cmdA).build());

        // Current period (today): +15 purchase, -5 expenditure
        mockMvc.perform(post("/api/purchases").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":15,\"purchaseDate\":\"%s\",\"supplierName\":\"CurSup\"}",
                                baseA.getId(), equip1.getId(), today)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/expenditures").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":5,\"expenditureDate\":\"%s\",\"reason\":\"Cur drill\"}",
                                baseA.getId(), equip1.getId(), today)))
                .andExpect(status().isCreated());

        // Assign 20 units (active) and 10 units (then return)
        long asn1 = objectMapper.readTree(mockMvc.perform(post("/api/assignments").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"personnelName\":\"Capt. A\",\"quantity\":20,\"assignmentDate\":\"%s\"}",
                                baseA.getId(), equip1.getId(), today)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();

        long asn2 = objectMapper.readTree(mockMvc.perform(post("/api/assignments").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"personnelName\":\"Lt. B\",\"quantity\":10,\"assignmentDate\":\"%s\"}",
                                baseA.getId(), equip1.getId(), today)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).path("data").path("id").asLong();

        // Exceeding assignable stock (125 - 30 = 95) -> 96 must fail
        mockMvc.perform(post("/api/assignments").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"personnelName\":\"Lt. C\",\"quantity\":96,\"assignmentDate\":\"%s\"}",
                                baseA.getId(), equip1.getId(), today)))
                .andExpect(status().isBadRequest());

        // Reject invalid transition on active assignment (status=ASSIGNED)
        mockMvc.perform(put("/api/assignments/" + asn1).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ASSIGNED\"}"))
                .andExpect(status().isBadRequest());

        // Return asn2 -> active assigned becomes 20, assignable becomes 105
        mockMvc.perform(put("/api/assignments/" + asn2).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RETURNED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("RETURNED"));

        // DEF-06 fixed: updating an already RETURNED assignment or setting returnDate < assignmentDate is rejected
        mockMvc.perform(put("/api/assignments/" + asn2).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ASSIGNED\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/assignments/" + asn1).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"returnDate\":\"%s\"}", today.minusDays(2))))
                .andExpect(status().isBadRequest());

        // Verify period [today - 5 days, today]
        mockMvc.perform(get("/api/inventory/" + baseA.getId())
                        .param("startDate", today.minusDays(5).toString())
                        .param("endDate", today.toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].openingBalance").value(115))
                .andExpect(jsonPath("$.data[0].purchases").value(15))
                .andExpect(jsonPath("$.data[0].netMovement").value(15))
                .andExpect(jsonPath("$.data[0].expended").value(5))
                .andExpect(jsonPath("$.data[0].closingBalance").value(125))
                .andExpect(jsonPath("$.data[0].assigned").value(20))
                .andExpect(jsonPath("$.data[0].availableToAssign").value(105));
    }
}
