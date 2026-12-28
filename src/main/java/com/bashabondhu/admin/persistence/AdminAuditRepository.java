package com.bashabondhu.admin.persistence;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;
import java.util.UUID;

public interface AdminAuditRepository extends Repository<AdminAuditRecord, UUID>, AdminAuditRepositoryCustom {
    <S extends AdminAuditRecord> S save(S record);
    Page<AdminAuditRecord> findByEntityTypeIgnoreCaseAndEntityIdOrderByOccurredAtDesc(
            String entityType, String entityId, Pageable pageable);
    Page<AdminAuditRecord> findByActorIdOrderByOccurredAtDesc(UUID actorId, Pageable pageable);
}
