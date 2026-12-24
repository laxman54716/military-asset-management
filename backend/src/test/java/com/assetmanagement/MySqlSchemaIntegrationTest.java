package com.assetmanagement;

import com.assetmanagement.dto.ExpenditureRequest;
import com.assetmanagement.entity.Base;
import com.assetmanagement.entity.EquipmentType;
import com.assetmanagement.entity.InventoryBalance;
import com.assetmanagement.entity.Purchase;
import com.assetmanagement.entity.User;
import com.assetmanagement.exception.BadRequestException;
import com.assetmanagement.repository.*;
import com.assetmanagement.service.ExpenditureService;
import com.assetmanagement.service.InventoryAccountingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("mysqltest")
@EnabledIfSystemProperty(named = "runMysqlTests", matches = "true")
class MySqlSchemaIntegrationTest {

    @Autowired private BaseRepository baseRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EquipmentTypeRepository equipmentTypeRepository;
    @Autowired private InventoryBalanceRepository inventoryBalanceRepository;
    @Autowired private PurchaseRepository purchaseRepository;
    @Autowired private ExpenditureService expenditureService;
    @Autowired private InventoryAccountingService accountingService;

    @Test
    void flywaySeededDataAndMySqlConstraintsAreEnforced() {
        assertTrue(baseRepository.count() >= 3);
        assertTrue(equipmentTypeRepository.count() >= 5);
        assertTrue(userRepository.findByEmail("admin@assetmanager.demo").isPresent());
        assertTrue(userRepository.findByEmail("commander.northern@assetmanager.demo").isPresent());
        assertTrue(userRepository.findByEmail("officer-verma.northern@assetmanager.demo").isPresent());

        assertThrows(DataIntegrityViolationException.class, () ->
                baseRepository.saveAndFlush(Base.builder()
                        .baseCode("NLB-01").baseName("Duplicate").location("Loc").build())
        );

        Base base = baseRepository.findByBaseCode("NLB-01").orElseThrow();
        EquipmentType eq = equipmentTypeRepository.findByEquipmentCode("VEH-UTL-01").orElseThrow();
        assertThrows(DataIntegrityViolationException.class, () ->
                inventoryBalanceRepository.saveAndFlush(InventoryBalance.builder()
                        .base(base).equipmentType(eq).openingBalance(10).build())
        );

        User admin = userRepository.findByEmail("admin@assetmanager.demo").orElseThrow();
        assertThrows(DataAccessException.class, () ->
                purchaseRepository.saveAndFlush(Purchase.builder()
                        .purchaseReference("PUR-CHK-001").base(base).equipmentType(eq)
                        .quantity(0).purchaseDate(LocalDate.now()).supplierName("Sup").createdBy(admin).build())
        );
    }

    @Test
    void concurrentExpendituresDoNotOversellInventoryInMySql() throws Exception {
        Base westBase = baseRepository.findByBaseCode("WLB-03").orElseThrow();
        EquipmentType radio = equipmentTypeRepository.findByEquipmentCode("COM-RAD-02").orElseThrow();
        User admin = userRepository.findByEmail("admin@assetmanager.demo").orElseThrow();

        int before = accountingService.getCurrentPhysicalBalance(westBase.getId(), radio.getId());
        if (before < 10) {
            purchaseRepository.saveAndFlush(Purchase.builder()
                    .purchaseReference("PUR-CONC-" + System.nanoTime())
                    .base(westBase)
                    .equipmentType(radio)
                    .quantity(20 - Math.min(0, before))
                    .purchaseDate(LocalDate.now())
                    .supplierName("Test Replenishment")
                    .createdBy(admin)
                    .build());
            before = accountingService.getCurrentPhysicalBalance(westBase.getId(), radio.getId());
        }
        // Request > 50% of available stock in 2 simultaneous threads -> only 1 can succeed, 1 must fail
        int reqQty = Math.max(1, (before / 2) + 2);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        for (int i = 0; i < 2; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await(5, TimeUnit.SECONDS);
                try {
                    ExpenditureRequest req = new ExpenditureRequest();
                    req.setBaseId(westBase.getId());
                    req.setEquipmentTypeId(radio.getId());
                    req.setQuantity(reqQty);
                    req.setExpenditureDate(LocalDate.now());
                    req.setReason("Concurrent test " + idx);
                    expenditureService.recordExpenditure(admin, req, "127.0.0.1");
                    return true;
                } catch (BadRequestException ex) {
                    return false;
                }
            }));
        }

        ready.await(5, TimeUnit.SECONDS);
        go.countDown();

        int successes = 0;
        for (Future<Boolean> f : futures) {
            if (f.get(15, TimeUnit.SECONDS)) successes++;
        }
        pool.shutdown();

        assertEquals(1, successes, "Only one concurrent expenditure should succeed when combined qty exceeds stock");
        int after = accountingService.getCurrentPhysicalBalance(westBase.getId(), radio.getId());
        assertEquals(before - reqQty, after);
        assertTrue(after >= 0);
    }
}
