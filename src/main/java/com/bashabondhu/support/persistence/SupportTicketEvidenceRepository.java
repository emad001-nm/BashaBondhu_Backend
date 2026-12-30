package com.bashabondhu.support.persistence;

import com.bashabondhu.support.domain.SupportTicketEvidence;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SupportTicketEvidenceRepository extends MongoRepository<SupportTicketEvidence, UUID> {
    List<SupportTicketEvidence> findByTicketIdOrderByUploadedAtAsc(UUID ticketId);
    List<SupportTicketEvidence> findByTicketIdInOrderByUploadedAtAsc(Collection<UUID> ticketIds);
}
