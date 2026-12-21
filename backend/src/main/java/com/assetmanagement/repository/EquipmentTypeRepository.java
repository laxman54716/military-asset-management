package com.assetmanagement.repository;

import com.assetmanagement.entity.EquipmentType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface EquipmentTypeRepository extends JpaRepository<EquipmentType, Long> {
    Optional<EquipmentType> findByEquipmentCode(String equipmentCode);
    boolean existsByEquipmentCode(String equipmentCode);
}
