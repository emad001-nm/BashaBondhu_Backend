package com.bashabondhu.admin.persistence;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.util.UUID;

public interface AdminAuditRepositoryCustom {
    Page<AdminAuditRecord> search(UUID actorId, String actorRole, String actionType,
                                  String entityType, String entityId, Instant from, Instant to, Pageable pageable);
}
