package com.bashabondhu.support.persistence;

import com.bashabondhu.support.domain.SupportTicketEvidence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface SupportTicketEvidenceRepository extends JpaRepository<SupportTicketEvidence, UUID> {
    List<SupportTicketEvidence> findByTicketIdOrderByUploadedAtAsc(UUID ticketId);
}
