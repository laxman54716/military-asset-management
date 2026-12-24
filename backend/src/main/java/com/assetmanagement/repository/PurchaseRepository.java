package com.assetmanagement.repository;

import com.assetmanagement.entity.Purchase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

    @Query("""
        SELECT p FROM Purchase p
        WHERE (:baseId IS NULL OR p.base.id = :baseId)
          AND (:equipId IS NULL OR p.equipmentType.id = :equipId)
          AND (:startDate IS NULL OR p.purchaseDate >= :startDate)
          AND (:endDate IS NULL OR p.purchaseDate <= :endDate)
        ORDER BY p.purchaseDate DESC, p.createdAt DESC
    """)
    Page<Purchase> findFiltered(
        @Param("baseId") Long baseId,
        @Param("equipId") Long equipId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        Pageable pageable
    );

    @Query("""
        SELECT p FROM Purchase p
        WHERE (:baseId IS NULL OR p.base.id = :baseId)
          AND (:equipId IS NULL OR p.equipmentType.id = :equipId)
          AND (:startDate IS NULL OR p.purchaseDate >= :startDate)
          AND (:endDate IS NULL OR p.purchaseDate <= :endDate)
    """)
    List<Purchase> findAllMatching(
        @Param("baseId") Long baseId,
        @Param("equipId") Long equipId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );
    @Query("""
        SELECT p.base.id, p.equipmentType.id, SUM(p.quantity)
        FROM Purchase p
        WHERE (:baseId IS NULL OR p.base.id = :baseId)
          AND (:equipId IS NULL OR p.equipmentType.id = :equipId)
          AND p.purchaseDate < :beforeDate
        GROUP BY p.base.id, p.equipmentType.id
    """)
    List<Object[]> sumQuantitiesBefore(@Param("baseId") Long baseId, @Param("equipId") Long equipId, @Param("beforeDate") LocalDate beforeDate);

    @Query("""
        SELECT p.base.id, p.equipmentType.id, SUM(p.quantity)
        FROM Purchase p
        WHERE (:baseId IS NULL OR p.base.id = :baseId)
          AND (:equipId IS NULL OR p.equipmentType.id = :equipId)
          AND p.purchaseDate >= :startDate AND p.purchaseDate <= :endDate
        GROUP BY p.base.id, p.equipmentType.id
    """)
    List<Object[]> sumQuantitiesBetween(@Param("baseId") Long baseId, @Param("equipId") Long equipId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}
