package com.assetmanagement.repository;

import com.assetmanagement.entity.InventoryBalance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface InventoryBalanceRepository extends JpaRepository<InventoryBalance, Long> {
    Optional<InventoryBalance> findByBaseIdAndEquipmentTypeId(Long baseId, Long equipmentTypeId);
    List<InventoryBalance> findByBaseId(Long baseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ib FROM InventoryBalance ib WHERE ib.base.id = :baseId AND ib.equipmentType.id = :equipId")
    Optional<InventoryBalance> findForUpdate(@Param("baseId") Long baseId, @Param("equipId") Long equipId);
}
