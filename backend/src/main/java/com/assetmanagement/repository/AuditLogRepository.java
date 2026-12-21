package com.assetmanagement.repository;

import com.assetmanagement.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
        SELECT al FROM AuditLog al
        WHERE (:baseId IS NULL OR al.base.id = :baseId)
          AND (:action IS NULL OR al.action = :action)
          AND (:entityType IS NULL OR al.entityType = :entityType)
        ORDER BY al.createdAt DESC
    """)
    Page<AuditLog> findFiltered(
        @Param("baseId") Long baseId,
        @Param("action") String action,
        @Param("entityType") String entityType,
        Pageable pageable
    );
}
