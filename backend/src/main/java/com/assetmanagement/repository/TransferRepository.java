package com.assetmanagement.repository;

import com.assetmanagement.entity.Transfer;
import com.assetmanagement.enums.TransferStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransferRepository extends JpaRepository<Transfer, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Transfer t WHERE t.id = :id")
    Optional<Transfer> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT t.destinationBase.id, t.equipmentType.id, SUM(t.quantity)
        FROM Transfer t
        WHERE t.status = 'COMPLETED'
          AND (:baseId IS NULL OR t.destinationBase.id = :baseId)
          AND (:equipId IS NULL OR t.equipmentType.id = :equipId)
          AND t.updatedAt < :beforeTs
        GROUP BY t.destinationBase.id, t.equipmentType.id
    """)
    List<Object[]> sumCompletedInBefore(@Param("baseId") Long baseId, @Param("equipId") Long equipId, @Param("beforeTs") LocalDateTime beforeTs);

    @Query("""
        SELECT t.destinationBase.id, t.equipmentType.id, SUM(t.quantity)
        FROM Transfer t
        WHERE t.status = 'COMPLETED'
          AND (:baseId IS NULL OR t.destinationBase.id = :baseId)
          AND (:equipId IS NULL OR t.equipmentType.id = :equipId)
          AND t.updatedAt >= :startTs AND t.updatedAt < :endExclusiveTs
        GROUP BY t.destinationBase.id, t.equipmentType.id
    """)
    List<Object[]> sumCompletedInBetween(@Param("baseId") Long baseId, @Param("equipId") Long equipId, @Param("startTs") LocalDateTime startTs, @Param("endExclusiveTs") LocalDateTime endExclusiveTs);

    @Query("""
        SELECT t.sourceBase.id, t.equipmentType.id, SUM(t.quantity)
        FROM Transfer t
        WHERE t.status = 'COMPLETED'
          AND (:baseId IS NULL OR t.sourceBase.id = :baseId)
          AND (:equipId IS NULL OR t.equipmentType.id = :equipId)
          AND t.updatedAt < :beforeTs
        GROUP BY t.sourceBase.id, t.equipmentType.id
    """)
    List<Object[]> sumCompletedOutBefore(@Param("baseId") Long baseId, @Param("equipId") Long equipId, @Param("beforeTs") LocalDateTime beforeTs);

    @Query("""
        SELECT t.sourceBase.id, t.equipmentType.id, SUM(t.quantity)
        FROM Transfer t
        WHERE t.status = 'COMPLETED'
          AND (:baseId IS NULL OR t.sourceBase.id = :baseId)
          AND (:equipId IS NULL OR t.equipmentType.id = :equipId)
          AND t.updatedAt >= :startTs AND t.updatedAt < :endExclusiveTs
        GROUP BY t.sourceBase.id, t.equipmentType.id
    """)
    List<Object[]> sumCompletedOutBetween(@Param("baseId") Long baseId, @Param("equipId") Long equipId, @Param("startTs") LocalDateTime startTs, @Param("endExclusiveTs") LocalDateTime endExclusiveTs);

    @Query("""
        SELECT t FROM Transfer t
        WHERE (:baseId IS NULL OR t.sourceBase.id = :baseId OR t.destinationBase.id = :baseId)
          AND (:equipId IS NULL OR t.equipmentType.id = :equipId)
          AND (:status IS NULL OR t.status = :status)
        ORDER BY t.createdAt DESC
    """)
    Page<Transfer> findFiltered(
        @Param("baseId") Long baseId,
        @Param("equipId") Long equipId,
        @Param("status") TransferStatus status,
        Pageable pageable
    );

    List<Transfer> findByStatus(TransferStatus status);
}
