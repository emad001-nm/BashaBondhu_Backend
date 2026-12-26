package com.bashabondhu.workspace.support_agent;

import com.bashabondhu.support.domain.SupportPriority;
import com.bashabondhu.support.domain.SupportTicket;
import com.bashabondhu.support.domain.SupportTicketStatus;
import com.bashabondhu.support.persistence.SupportPriorityRepository;
import com.bashabondhu.support.persistence.SupportTicketRepository;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupportAgentOverviewService {
    private static final Set<SupportTicketStatus> RESOLVED = Set.of(
            SupportTicketStatus.RESOLVED, SupportTicketStatus.CLOSED);

    private final SupportTicketRepository tickets;
    private final SupportPriorityRepository priorities;

    public SupportAgentOverviewService(SupportTicketRepository tickets, SupportPriorityRepository priorities) {
        this.tickets = tickets;
        this.priorities = priorities;
    }

    @Transactional(readOnly = true)
    public SupportAgentOverviewView overview(UUID agentId) {
        List<SupportTicket> assigned = tickets.findAllByAssignedAgentId(agentId);
        Set<UUID> highPriorityIds = priorities.findAll().stream()
                .filter(SupportPriority::isActive)
                .filter(priority -> priority.getCode().matches("(?i).*(HIGH|URGENT|CRITICAL|P0|P1).*"))
                .map(SupportPriority::getId)
                .collect(java.util.stream.Collectors.toSet());

        List<SupportTicket> resolved = assigned.stream()
                .filter(ticket -> RESOLVED.contains(ticket.getStatus()))
                .filter(ticket -> ticket.getResolvedAt() != null)
                .toList();
        List<SupportTicket> responded = assigned.stream()
                .filter(ticket -> ticket.getFirstResponseAt() != null)
                .toList();
        long open = assigned.stream().filter(ticket -> ticket.getStatus() == SupportTicketStatus.OPEN).count();
        long active = assigned.stream().filter(ticket -> !RESOLVED.contains(ticket.getStatus())).count();
        long inProgress = assigned.stream().filter(ticket -> ticket.getStatus() == SupportTicketStatus.IN_PROGRESS).count();
        long highPriority = assigned.stream()
                .filter(ticket -> !RESOLVED.contains(ticket.getStatus()))
                .filter(ticket -> highPriorityIds.contains(ticket.getPriorityId()))
                .count();

        return new SupportAgentOverviewView(
                open,
                active,
                inProgress,
                assigned.stream().filter(ticket -> RESOLVED.contains(ticket.getStatus())).count(),
                highPriority,
                averageMinutes(responded, true),
                averageMinutes(resolved, false));
    }

    private Long averageMinutes(List<SupportTicket> rows, boolean response) {
        if (rows.isEmpty()) return null;
        long total = rows.stream().mapToLong(ticket -> Duration.between(
                ticket.getCreatedAt(), response ? ticket.getFirstResponseAt() : ticket.getResolvedAt()).toMinutes()).sum();
        return total / rows.size();
    }
}
