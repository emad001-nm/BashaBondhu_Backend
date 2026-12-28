package com.bashabondhu.support.persistence;

import com.bashabondhu.support.domain.SupportTicket;
import com.bashabondhu.support.domain.SupportTicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;

public interface SupportTicketRepositoryCustom {
    Page<SupportTicket> search(String query, SupportTicketStatus status, UUID categoryId,
                               UUID priorityId, Boolean escalated, Pageable pageable);
}
