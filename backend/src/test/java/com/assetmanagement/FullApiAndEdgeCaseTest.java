package com.assetmanagement;

import com.assetmanagement.entity.*;
import com.assetmanagement.enums.Role;
import com.assetmanagement.repository.*;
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
class FullApiAndEdgeCaseTest {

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

    private Base baseNorth;
    private Base baseSouth;
    private EquipmentType eqVehicle;
    private EquipmentType eqRadio;
    private User officerSouth;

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

        baseNorth = baseRepository.save(Base.builder().baseCode("NLB-01").baseName("Northern Base").location("North").build());
        baseSouth = baseRepository.save(Base.builder().baseCode("SLB-02").baseName("Southern Base").location("South").build());

        eqVehicle = equipmentTypeRepository.save(EquipmentType.builder()
                .equipmentCode("VEH-01").equipmentName("Utility Vehicle").category("Vehicles").unitOfMeasure("Vehicles").build());
        eqRadio = equipmentTypeRepository.save(EquipmentType.builder()
                .equipmentCode("COM-01").equipmentName("Field Radio").category("Communication Equipment").unitOfMeasure("Units").build());

        inventoryBalanceRepository.save(InventoryBalance.builder().base(baseNorth).equipmentType(eqVehicle).openingBalance(20).build());
        inventoryBalanceRepository.save(InventoryBalance.builder().base(baseNorth).equipmentType(eqRadio).openingBalance(10).build());
        inventoryBalanceRepository.save(InventoryBalance.builder().base(baseSouth).equipmentType(eqVehicle).openingBalance(5).build());

        String enc = passwordEncoder.encode("Demo@1234");
        userRepository.save(User.builder().fullName("Admin").email("admin@assetmanager.demo").password(enc).role(Role.ADMIN).active(true).build());
        userRepository.save(User.builder().fullName("Cmd North").email("commander.northern@assetmanager.demo").password(enc).role(Role.BASE_COMMANDER).base(baseNorth).active(true).build());
        userRepository.save(User.builder().fullName("Officer North").email("officer-a.northern@assetmanager.demo").password(enc).role(Role.LOGISTICS_OFFICER).base(baseNorth).active(true).build());
        officerSouth = userRepository.save(User.builder().fullName("Officer South").email("officer-b.southern@assetmanager.demo").password(enc).role(Role.LOGISTICS_OFFICER).base(baseSouth).active(true).build());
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
    void purchaseAndExpenditureNegativeValidationsAndPagination() throws Exception {
        String adminToken = login("admin@assetmanager.demo");
        String cmdToken = login("commander.northern@assetmanager.demo");
        LocalDate today = LocalDate.now();

        // Purchase validation failures: qty=0, missing supplier, nonexistent baseId
        mockMvc.perform(post("/api/purchases").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":0,\"purchaseDate\":\"%s\",\"supplierName\":\"Sup\"}",
                                baseNorth.getId(), eqVehicle.getId(), today)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/purchases").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":5,\"purchaseDate\":\"%s\",\"supplierName\":\"\"}",
                                baseNorth.getId(), eqVehicle.getId(), today)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/purchases").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":99999,\"equipmentTypeId\":%d,\"quantity\":5,\"purchaseDate\":\"%s\",\"supplierName\":\"Sup\"}",
                                eqVehicle.getId(), today)))
                .andExpect(status().isNotFound());

        // Create 3 purchases on different dates for pagination & date filtering
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/purchases").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                            .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":2,\"purchaseDate\":\"%s\",\"supplierName\":\"Sup %d\"}",
                                    baseNorth.getId(), eqVehicle.getId(), today.minusDays(i), i)))
                    .andExpect(status().isCreated());
        }

        // Pagination: size=2 -> totalElements=3, totalPages=2, content.length=2
        mockMvc.perform(get("/api/purchases?page=0&size=2").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.content.length()").value(2));

        // Date filter: only today -> 1 result
        mockMvc.perform(get("/api/purchases")
                        .param("startDate", today.toString())
                        .param("endDate", today.toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        // Expenditure negative validations: missing reason, exceeding physical balance (26)
        mockMvc.perform(post("/api/expenditures").header("Authorization", "Bearer " + cmdToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":2,\"expenditureDate\":\"%s\",\"reason\":\"\"}",
                                baseNorth.getId(), eqVehicle.getId(), today)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/expenditures").header("Authorization", "Bearer " + cmdToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":999,\"expenditureDate\":\"%s\",\"reason\":\"Too high\"}",
                                baseNorth.getId(), eqVehicle.getId(), today)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dashboardEndpointsAuditFiltersAndUserUpdateLifecycle() throws Exception {
        String adminToken = login("admin@assetmanager.demo");
        String cmdToken = login("commander.northern@assetmanager.demo");
        LocalDate today = LocalDate.now();

        // Record purchase + transfer + expenditure to populate dashboard & audit logs
        mockMvc.perform(post("/api/purchases").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"baseId\":%d,\"equipmentTypeId\":%d,\"quantity\":8,\"purchaseDate\":\"%s\",\"supplierName\":\"RadioCo\"}",
                                baseNorth.getId(), eqRadio.getId(), today)))
                .andExpect(status().isCreated());

        // Dashboard summary, movements, recent-transactions with filters
        mockMvc.perform(get("/api/dashboard/summary")
                        .param("baseId", baseNorth.getId().toString())
                        .param("equipmentTypeId", eqRadio.getId().toString())
                        .param("startDate", today.minusDays(5).toString())
                        .param("endDate", today.toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.openingBalance").value(10))
                .andExpect(jsonPath("$.data.netMovement").value(8))
                .andExpect(jsonPath("$.data.closingBalance").value(18));

        mockMvc.perform(get("/api/dashboard/movements")
                        .param("baseId", baseNorth.getId().toString())
                        .header("Authorization", "Bearer " + cmdToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPurchases").value(8))
                .andExpect(jsonPath("$.data.transactions.length()").value(1));

        mockMvc.perform(get("/api/dashboard/recent-transactions?limit=5")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()", greaterThanOrEqualTo(1)));

        // Audit logs filter by entityType=PURCHASE
        mockMvc.perform(get("/api/audit-logs?entityType=PURCHASE&page=0&size=5")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].entityType").value("PURCHASE"));

        // User update: deactivate & reactivate officerSouth, reject short password on create
        mockMvc.perform(post("/api/users").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("{\"fullName\":\"Short\",\"email\":\"officer-s.southern@assetmanager.demo\",\"password\":\"123\",\"role\":\"LOGISTICS_OFFICER\",\"baseId\":%d}",
                                baseSouth.getId())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/users/" + officerSouth.getId()).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        mockMvc.perform(put("/api/users/" + officerSouth.getId()).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));

        // Nonexistent base returns 404
        mockMvc.perform(get("/api/bases/99999").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }
}
