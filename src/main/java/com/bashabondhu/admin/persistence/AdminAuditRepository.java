package com.bashabondhu.admin.persistence;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;

public interface AdminAuditRepository extends JpaRepository<AdminAuditRecord, UUID>, JpaSpecificationExecutor<AdminAuditRecord> {
    Page<AdminAuditRecord> findByEntityTypeIgnoreCaseAndEntityIdOrderByOccurredAtDesc(
            String entityType, String entityId, Pageable pageable);
}
