package com.bashabondhu.support.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.support.api.SupportDtos.*;
import com.bashabondhu.support.domain.*;
import com.bashabondhu.support.persistence.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SupportManagementService {
    private final SupportTicketRepository tickets;
    private final SupportCategoryRepository categories;
    private final SupportPriorityRepository priorities;
    private final SupportTicketHistoryRepository history;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final MongoTemplate mongo;

    public SupportManagementService(SupportTicketRepository t, SupportCategoryRepository c, SupportPriorityRepository p,
                                    SupportTicketHistoryRepository h, UserAccountRepository u, AdminAuditRepository a,
                                    MongoTemplate mongo) {
        tickets = t; categories = c; priorities = p; history = h; users = u; audits = a; this.mongo = mongo;
    }

    public Summary summary() {
        Query q = new Query();
        q.fields().include("status").include("priority_id").include("first_response_at").include("resolved_at").include("created_at");
        List<SupportTicket> all = mongo.find(q, SupportTicket.class);
        Map<UUID, SupportPriority> priorityMap = priorities.findAll().stream()
                .collect(Collectors.toMap(SupportPriority::getId, p -> p, (a, b) -> a));
        long resolved = 0, minutes = 0, overdue = 0;
        Instant now = Instant.now();
        for (SupportTicket t : all) {
            if (t.getResolvedAt() != null) {
                resolved++;
                minutes += Duration.between(t.getCreatedAt(), t.getResolvedAt()).toMinutes();
            }
            SupportPriority p = priorityMap.get(t.getPriorityId());
            if (p != null && t.getFirstResponseAt() == null
                    && t.getStatus() != SupportTicketStatus.CLOSED
                    && t.getStatus() != SupportTicketStatus.RESOLVED
                    && Duration.between(t.getCreatedAt(), now).toMinutes() > p.getResponseTargetMinutes()) {
                overdue++;
            }
        }
        return new Summary(all.size(), tickets.countByStatus(SupportTicketStatus.OPEN),
                tickets.countByStatus(SupportTicketStatus.IN_PROGRESS),
                tickets.countByStatus(SupportTicketStatus.WAITING_CUSTOMER),
                tickets.countByStatus(SupportTicketStatus.RESOLVED),
                tickets.countByEscalatedTrue(), overdue, resolved == 0 ? 0 : minutes / resolved);
    }

    public List<Category> categories() {
        return categories.findAllByOrderByDisplayOrderAscNameAsc().stream().map(this::category).toList();
    }

    public List<Priority> priorities() {
        return priorities.findAllByOrderBySortOrderAscNameAsc().stream().map(this::priority).toList();
    }

    public List<UserAccount> agents() {
        return users.findByRoleAndStatusOrderByFullNameAsc(Role.SUPPORT_AGENT, AccountStatus.ACTIVE);
    }

    public Page<Ticket> tickets(String query, SupportTicketStatus status, UUID categoryId,
                                UUID priorityId, Boolean escalated, Pageable pageable) {
        Page<SupportTicket> page = tickets.search(query, status, categoryId, priorityId, escalated, pageable);
        List<SupportTicket> rows = page.getContent();
        Map<UUID, SupportCategory> categoryMap = categories.findAllById(rows.stream()
                .map(SupportTicket::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(SupportCategory::getId, c -> c));
        Map<UUID, SupportPriority> priorityMap = priorities.findAllById(rows.stream()
                .map(SupportTicket::getPriorityId).filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(SupportPriority::getId, p -> p));
        Map<UUID, UserAccount> agentMap = users.findAllById(rows.stream()
                .map(SupportTicket::getAssignedAgentId).filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(UserAccount::getId, u -> u));
        List<Ticket> result = rows.stream().map(t -> view(t, false,
                categoryMap.get(t.getCategoryId()), priorityMap.get(t.getPriorityId()),
                agentMap.get(t.getAssignedAgentId()))).toList();
        return new org.springframework.data.domain.PageImpl<>(result, pageable, page.getTotalElements());
    }

    public Ticket detail(UUID id) { return view(require(id), true); }

    @Transactional
    public Category saveCategory(UUID actor, UUID id, CategoryRequest req, String remote) {
        SupportCategory c = id == null
                ? new SupportCategory(req.name(), req.slug(), req.description(), req.displayOrder(), req.active())
                : categories.findById(id).orElseThrow(() -> new NotFoundException("Support category not found."));
        if ((id == null || !c.getSlug().equals(req.slug())) && categories.existsBySlugIgnoreCase(req.slug()))
            throw new ConflictException("This support category slug is already used.");
        String before = id == null ? null : c.getName() + " / " + c.isActive();
        c.update(req.name(), req.slug(), req.description(), req.displayOrder(), req.active());
        c = categories.save(c);
        audit(actor, id == null ? "SUPPORT_CATEGORY_CREATED" : "SUPPORT_CATEGORY_UPDATED",
                "SUPPORT_CATEGORY", c.getId(), before, c.getName() + " / " + c.isActive(), remote);
        return category(c);
    }

    @Transactional
    public Priority savePriority(UUID actor, UUID id, PriorityRequest req, String remote) {
        SupportPriority p = id == null
                ? new SupportPriority(req.name(), req.code(), req.sortOrder(), req.responseTargetMinutes(), req.active())
                : priorities.findById(id).orElseThrow(() -> new NotFoundException("Support priority not found."));
        if ((id == null || !p.getCode().equals(req.code())) && priorities.existsByCodeIgnoreCase(req.code()))
            throw new ConflictException("This support priority code is already used.");
        String before = id == null ? null : p.getName() + " / " + p.getResponseTargetMinutes() + "m / " + p.isActive();
        p.update(req.name(), req.code(), req.sortOrder(), req.responseTargetMinutes(), req.active());
        p = priorities.save(p);
        audit(actor, id == null ? "SUPPORT_PRIORITY_CREATED" : "SUPPORT_PRIORITY_UPDATED",
                "SUPPORT_PRIORITY", p.getId(), before, p.getName() + " / " + p.getResponseTargetMinutes() + "m / " + p.isActive(), remote);
        return priority(p);
    }

    @Transactional
    public Ticket assign(UUID actor, UUID id, AssignRequest req, String remote) {
        SupportTicket t = require(id);
        UUID old = t.getAssignedAgentId();
        UserAccount agent = null;
        if (req.agentId() != null) {
            agent = users.findById(req.agentId()).orElseThrow(() -> new NotFoundException("Support agent not found."));
            if (agent.getRole() != Role.SUPPORT_AGENT || agent.getStatus() != AccountStatus.ACTIVE)
                throw new ConflictException("Only active support agents can receive tickets.");
        }
        t.assign(req.agentId());
        t = tickets.save(t);
        String next = agent == null ? "Unassigned" : agent.getFullName();
        record(t, "ASSIGNED", old == null ? "Unassigned" : old.toString(), next, req.reason(), actor);
        audit(actor, "SUPPORT_TICKET_ASSIGNED", "SUPPORT_TICKET", t.getId(),
                old == null ? null : old.toString(), next + "; " + req.reason(), remote);
        return view(t, true);
    }

    @Transactional
    public Ticket changeStatus(UUID actor, UUID id, StatusRequest req, String remote) {
        SupportTicket t = require(id);
        SupportTicketStatus old = t.getStatus(), next = req.status();
        if (old == next) throw new ConflictException("Ticket already has this status.");
        if (old == SupportTicketStatus.CLOSED || old == SupportTicketStatus.RESOLVED)
            throw new ConflictException("A resolved or closed ticket cannot be reopened from this action.");
        t.changeStatus(next);
        t = tickets.save(t);
        record(t, "STATUS_CHANGED", old.name(), next.name(), req.reason(), actor);
        audit(actor, "SUPPORT_TICKET_STATUS_CHANGED", "SUPPORT_TICKET", t.getId(),
                old.name(), next.name() + "; " + req.reason(), remote);
        return view(t, true);
    }

    @Transactional
    public Ticket escalate(UUID actor, UUID id, EscalateRequest req, String remote) {
        SupportTicket t = require(id);
        if (t.isEscalated()) throw new ConflictException("Ticket is already escalated.");
        t.escalate(req.reason());
        t = tickets.save(t);
        record(t, "ESCALATED", null, req.reason().trim(), req.reason(), actor);
        audit(actor, "SUPPORT_TICKET_ESCALATED", "SUPPORT_TICKET", t.getId(), null, req.reason().trim(), remote);
        return view(t, true);
    }

    public List<AgentPerformance> performance() {
        Map<UUID, List<SupportTicket>> grouped = tickets.findAll().stream()
                .filter(t -> t.getAssignedAgentId() != null)
                .collect(Collectors.groupingBy(SupportTicket::getAssignedAgentId));
        Map<UUID, UserAccount> active = users.findByRoleAndStatusOrderByFullNameAsc(Role.SUPPORT_AGENT, AccountStatus.ACTIVE)
                .stream().collect(Collectors.toMap(UserAccount::getId, u -> u));
        Set<UUID> ids = new HashSet<>(active.keySet());
        ids.addAll(grouped.keySet());
        return ids.stream().map(id -> {
            UserAccount u = active.get(id);
            List<SupportTicket> rows = grouped.getOrDefault(id, List.of());
            List<SupportTicket> done = rows.stream().filter(t -> t.getResolvedAt() != null).toList();
            long average = done.isEmpty() ? 0 :
                    done.stream().mapToLong(t -> Duration.between(t.getCreatedAt(), t.getResolvedAt()).toMinutes()).sum() / done.size();
            return new AgentPerformance(id, u == null ? "Former agent" : u.getFullName(), rows.size(),
                    rows.stream().filter(t -> t.getStatus() != SupportTicketStatus.RESOLVED
                            && t.getStatus() != SupportTicketStatus.CLOSED).count(),
                    done.size(), average);
        }).sorted(Comparator.comparing(AgentPerformance::name)).toList();
    }

    private Ticket view(SupportTicket t, boolean includeHistory) {
        SupportCategory c = categories.findById(t.getCategoryId()).orElse(null);
        SupportPriority p = priorities.findById(t.getPriorityId()).orElse(null);
        UserAccount a = t.getAssignedAgentId() == null ? null : users.findById(t.getAssignedAgentId()).orElse(null);
        return view(t, includeHistory, c, p, a);
    }

    private Ticket view(SupportTicket t, boolean includeHistory, SupportCategory c, SupportPriority p, UserAccount a) {
        List<History> h = includeHistory ? history.findByTicketIdOrderByOccurredAtDesc(t.getId()).stream()
                .map(x -> new History(x.getId(), x.getActionType(), x.getPreviousValue(), x.getNewValue(),
                        x.getReason(), x.getActorId(), x.getOccurredAt())).toList() : List.of();
        return new Ticket(t.getId(), t.getTicketReference(), t.getRequesterId(), t.getBookingId(),
                t.getCategoryId(), c == null ? "Unknown category" : c.getName(),
                t.getPriorityId(), p == null ? "Unknown priority" : p.getName(),
                p == null ? 0 : p.getResponseTargetMinutes(),
                t.getSubject(), t.getDescription(), t.getStatus(), t.getAssignedAgentId(),
                a == null ? null : a.getFullName(), t.isEscalated(), t.getEscalationReason(),
                t.getEscalatedAt(), t.getFirstResponseAt(), t.getResolvedAt(),
                t.getCreatedAt(), t.getUpdatedAt(), h);
    }

    private SupportTicket require(UUID id) {
        return tickets.findById(id).orElseThrow(() -> new NotFoundException("Support ticket not found."));
    }
    private Category category(SupportCategory c) {
        return new Category(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getDisplayOrder(), c.isActive());
    }
    private Priority priority(SupportPriority p) {
        return new Priority(p.getId(), p.getName(), p.getCode(), p.getSortOrder(), p.getResponseTargetMinutes(), p.isActive());
    }
    private void record(SupportTicket t, String action, String old, String next, String reason, UUID actor) {
        history.save(new SupportTicketHistory(t.getId(), action, old, next, reason.trim(), actor));
    }
    private void audit(UUID actor, String action, String type, UUID id, String old, String next, String remote) {
        audits.save(new AdminAuditRecord(actor, action, type, id.toString(), old, next, remote));
    }
}
