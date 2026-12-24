package com.assetmanagement.repository;

import com.assetmanagement.entity.Assignment;
import com.assetmanagement.enums.AssignmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    @Query("""
        SELECT a FROM Assignment a
        WHERE (:baseId IS NULL OR a.base.id = :baseId)
          AND (:equipId IS NULL OR a.equipmentType.id = :equipId)
          AND (:status IS NULL OR a.status = :status)
        ORDER BY a.assignmentDate DESC, a.createdAt DESC
    """)
    Page<Assignment> findFiltered(
        @Param("baseId") Long baseId,
        @Param("equipId") Long equipId,
        @Param("status") AssignmentStatus status,
        Pageable pageable
    );

    List<Assignment> findByStatus(AssignmentStatus status);
    @Query("""
        SELECT a.base.id, a.equipmentType.id, SUM(a.quantity)
        FROM Assignment a
        WHERE a.status = 'ASSIGNED'
          AND (:baseId IS NULL OR a.base.id = :baseId)
          AND (:equipId IS NULL OR a.equipmentType.id = :equipId)
          AND a.assignmentDate <= :endDate
        GROUP BY a.base.id, a.equipmentType.id
    """)
    List<Object[]> sumActiveAssignedUpTo(@Param("baseId") Long baseId, @Param("equipId") Long equipId, @Param("endDate") LocalDate endDate);
}
