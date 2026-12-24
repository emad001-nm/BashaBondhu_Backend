package com.bashabondhu.support.persistence;
import com.bashabondhu.support.domain.SupportTicketHistory;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface SupportTicketHistoryRepository extends JpaRepository<SupportTicketHistory,UUID>{List<SupportTicketHistory> findByTicketIdOrderByOccurredAtDesc(UUID ticketId);}
