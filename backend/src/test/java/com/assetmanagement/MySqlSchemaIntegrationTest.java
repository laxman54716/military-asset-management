package com.assetmanagement;

import com.assetmanagement.entity.Base;
import com.assetmanagement.entity.EquipmentType;
import com.assetmanagement.entity.InventoryBalance;
import com.assetmanagement.entity.Purchase;
import com.assetmanagement.entity.User;
import com.assetmanagement.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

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

    @Test
    void flywaySeededDataAndMySqlConstraintsAreEnforced() {
        // 1. Flyway V1-V3 executed cleanly on isolated MySQL 8 military_asset_test_db
        assertTrue(baseRepository.count() >= 3);
        assertTrue(equipmentTypeRepository.count() >= 5);
        assertTrue(userRepository.findByEmail("admin@assetmanager.demo").isPresent());
        assertTrue(userRepository.findByEmail("commander.northern@assetmanager.demo").isPresent());
        assertTrue(userRepository.findByEmail("officer-verma.northern@assetmanager.demo").isPresent());

        // 2. UNIQUE constraint on base_code
        assertThrows(DataIntegrityViolationException.class, () ->
                baseRepository.saveAndFlush(Base.builder()
                        .baseCode("NLB-01").baseName("Duplicate").location("Loc").build())
        );

        // 3. UNIQUE constraint on (base_id, equipment_type_id) in inventory_balances
        Base base = baseRepository.findByBaseCode("NLB-01").orElseThrow();
        EquipmentType eq = equipmentTypeRepository.findByEquipmentCode("VEH-UTL-01").orElseThrow();
        assertThrows(DataIntegrityViolationException.class, () ->
                inventoryBalanceRepository.saveAndFlush(InventoryBalance.builder()
                        .base(base).equipmentType(eq).openingBalance(10).build())
        );

        // 4. CHECK constraint (quantity > 0) on purchases
        User admin = userRepository.findByEmail("admin@assetmanager.demo").orElseThrow();
        assertThrows(DataAccessException.class, () ->
                purchaseRepository.saveAndFlush(Purchase.builder()
                        .purchaseReference("PUR-CHK-001").base(base).equipmentType(eq)
                        .quantity(0).purchaseDate(LocalDate.now()).supplierName("Sup").createdBy(admin).build())
        );
    }
}
