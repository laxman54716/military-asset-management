package com.assetmanagement.repository;

import com.assetmanagement.entity.Transfer;
import com.assetmanagement.enums.TransferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface TransferRepository extends JpaRepository<Transfer, Long> {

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
