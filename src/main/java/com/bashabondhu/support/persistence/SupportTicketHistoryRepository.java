package com.bashabondhu.support.persistence;

import com.bashabondhu.support.domain.SupportTicketHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SupportTicketHistoryRepository extends MongoRepository<SupportTicketHistory, UUID> {
    List<SupportTicketHistory> findByTicketIdOrderByOccurredAtDesc(UUID ticketId);
    List<SupportTicketHistory> findByTicketIdInOrderByOccurredAtDesc(Collection<UUID> ticketIds);
}
