package com.assetmanagement.repository;

import com.assetmanagement.entity.Expenditure;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface ExpenditureRepository extends JpaRepository<Expenditure, Long> {

    @Query("""
        SELECT e FROM Expenditure e
        WHERE (:baseId IS NULL OR e.base.id = :baseId)
          AND (:equipId IS NULL OR e.equipmentType.id = :equipId)
          AND (:startDate IS NULL OR e.expenditureDate >= :startDate)
          AND (:endDate IS NULL OR e.expenditureDate <= :endDate)
        ORDER BY e.expenditureDate DESC, e.createdAt DESC
    """)
    Page<Expenditure> findFiltered(
        @Param("baseId") Long baseId,
        @Param("equipId") Long equipId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate,
        Pageable pageable
    );

    @Query("""
        SELECT e FROM Expenditure e
        WHERE (:baseId IS NULL OR e.base.id = :baseId)
          AND (:equipId IS NULL OR e.equipmentType.id = :equipId)
          AND (:startDate IS NULL OR e.expenditureDate >= :startDate)
          AND (:endDate IS NULL OR e.expenditureDate <= :endDate)
    """)
    List<Expenditure> findAllMatching(
        @Param("baseId") Long baseId,
        @Param("equipId") Long equipId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );
    @Query("""
        SELECT e.base.id, e.equipmentType.id, SUM(e.quantity)
        FROM Expenditure e
        WHERE (:baseId IS NULL OR e.base.id = :baseId)
          AND (:equipId IS NULL OR e.equipmentType.id = :equipId)
          AND e.expenditureDate < :beforeDate
        GROUP BY e.base.id, e.equipmentType.id
    """)
    List<Object[]> sumQuantitiesBefore(@Param("baseId") Long baseId, @Param("equipId") Long equipId, @Param("beforeDate") LocalDate beforeDate);

    @Query("""
        SELECT e.base.id, e.equipmentType.id, SUM(e.quantity)
        FROM Expenditure e
        WHERE (:baseId IS NULL OR e.base.id = :baseId)
          AND (:equipId IS NULL OR e.equipmentType.id = :equipId)
          AND e.expenditureDate >= :startDate AND e.expenditureDate <= :endDate
        GROUP BY e.base.id, e.equipmentType.id
    """)
    List<Object[]> sumQuantitiesBetween(@Param("baseId") Long baseId, @Param("equipId") Long equipId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}
