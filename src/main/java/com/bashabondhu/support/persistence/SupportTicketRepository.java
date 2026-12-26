package com.bashabondhu.support.persistence;
import com.bashabondhu.support.domain.*;import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.JpaSpecificationExecutor;import java.util.*;
public interface SupportTicketRepository extends JpaRepository<SupportTicket,UUID>,JpaSpecificationExecutor<SupportTicket>{long countByStatus(SupportTicketStatus status);long countByEscalatedTrue();List<SupportTicket> findAllByOrderByCreatedAtDesc();List<SupportTicket> findByRequesterIdOrderByCreatedAtDesc(UUID requesterId);}
