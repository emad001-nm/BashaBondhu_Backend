package com.bashabondhu.support.persistence;

import com.bashabondhu.support.domain.SupportTicket;
import com.bashabondhu.support.domain.SupportTicketStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface SupportTicketRepository extends MongoRepository<SupportTicket, UUID>, SupportTicketRepositoryCustom {
    long countByStatus(SupportTicketStatus status);
    long countByEscalatedTrue();
    List<SupportTicket> findAllByOrderByCreatedAtDesc();
    List<SupportTicket> findTop100ByOrderByCreatedAtDesc();
    List<SupportTicket> findTop100ByAssignedAgentIdOrderByCreatedAtDesc(UUID agentId);
    List<SupportTicket> findByRequesterIdOrderByCreatedAtDesc(UUID requesterId);
    List<SupportTicket> findAllByAssignedAgentId(UUID agentId);
}
