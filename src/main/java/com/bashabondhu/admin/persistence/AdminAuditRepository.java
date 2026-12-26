package com.bashabondhu.admin.persistence;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import org.springframework.data.repository.Repository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;

public interface AdminAuditRepository extends Repository<AdminAuditRecord, UUID>, JpaSpecificationExecutor<AdminAuditRecord> {
    <S extends AdminAuditRecord> S save(S record);
    Page<AdminAuditRecord> findByEntityTypeIgnoreCaseAndEntityIdOrderByOccurredAtDesc(
            String entityType, String entityId, Pageable pageable);
    Page<AdminAuditRecord> findByActorIdOrderByOccurredAtDesc(UUID actorId, Pageable pageable);
}
