package com.bashabondhu.workspace.support_agent;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.booking.persistence.BookingStatusHistoryRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.dispute.domain.*;
import com.bashabondhu.dispute.persistence.*;
import com.bashabondhu.dispute.application.DisputeManagementService;
import com.bashabondhu.payment.domain.*;
import com.bashabondhu.payment.persistence.PaymentTransactionRepository;
import com.bashabondhu.support.domain.*;
import com.bashabondhu.support.persistence.*;
import com.bashabondhu.provider.application.CloudinaryPrivateStorage;
import org.springframework.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/v1/support-agent")
@PreAuthorize("hasRole('SUPPORT_AGENT')")
public class SupportAgentOperationsController {
    private final SupportTicketRepository tickets;
    private final SupportTicketHistoryRepository ticketHistory;
    private final SupportTicketEvidenceRepository ticketEvidence;
    private final SupportCategoryRepository categories;
    private final SupportPriorityRepository priorities;
    private final DisputeCaseRepository disputes;
    private final DisputeHistoryRepository disputeHistory;
    private final DisputeEvidenceRepository disputeEvidence;
    private final PaymentTransactionRepository payments;
    private final BookingRepository bookings;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final CloudinaryPrivateStorage storage;
    private final DisputeManagementService disputeManagement;
    private final BookingStatusHistoryRepository bookingHistory;

    public SupportAgentOperationsController(SupportTicketRepository tickets, SupportTicketHistoryRepository ticketHistory,
            SupportTicketEvidenceRepository ticketEvidence, SupportCategoryRepository categories, SupportPriorityRepository priorities,
            DisputeCaseRepository disputes, DisputeHistoryRepository disputeHistory, DisputeEvidenceRepository disputeEvidence,
            PaymentTransactionRepository payments, BookingRepository bookings, UserAccountRepository users, AdminAuditRepository audits,
            CloudinaryPrivateStorage storage, DisputeManagementService disputeManagement,BookingStatusHistoryRepository bookingHistory) {
        this.tickets=tickets; this.ticketHistory=ticketHistory; this.ticketEvidence=ticketEvidence; this.categories=categories;
        this.priorities=priorities; this.disputes=disputes; this.disputeHistory=disputeHistory; this.disputeEvidence=disputeEvidence;
        this.payments=payments; this.bookings=bookings; this.users=users; this.audits=audits;this.storage=storage;this.disputeManagement=disputeManagement;this.bookingHistory=bookingHistory;
    }

    @GetMapping("/tickets")
    public List<TicketView> tickets(@AuthenticationPrincipal UUID actor, @RequestParam(defaultValue="assigned") String queue) {
        List<SupportTicket> rows = "all".equalsIgnoreCase(queue)
                ? tickets.findTop100ByOrderByCreatedAtDesc().stream()
                    .filter(t -> t.getAssignedAgentId()==null || actor.equals(t.getAssignedAgentId()))
                    .toList()
                : tickets.findTop100ByAssignedAgentIdOrderByCreatedAtDesc(actor);
        return ticketViews(rows);
    }
    @GetMapping("/tickets/{id}") public TicketView ticket(@AuthenticationPrincipal UUID actor,@PathVariable UUID id){return ticketView(ownedTicket(actor,id));}
    @PostMapping("/tickets/{id}/claim") public TicketView claim(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,jakarta.servlet.http.HttpServletRequest request){
        SupportTicket t=requireTicket(id);if(t.getAssignedAgentId()!=null&&!actor.equals(t.getAssignedAgentId()))throw new ConflictException("This ticket is already assigned to another agent.");
        t.assign(actor);if(t.getStatus()==SupportTicketStatus.OPEN)t.changeStatus(SupportTicketStatus.ASSIGNED);tickets.save(t);
        ticketHistory.save(new SupportTicketHistory(id,"ASSIGNED",null,actor.toString(),"Claimed by support agent.",actor));audit(actor,"SUPPORT_TICKET_CLAIMED","SUPPORT_TICKET",t.getTicketReference(),null,actor.toString(),request.getRemoteAddr());return ticketView(t);
    }
    @PatchMapping("/tickets/{id}/status") public TicketView status(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody StatusBody body,jakarta.servlet.http.HttpServletRequest request){
        SupportTicket t=ownedTicket(actor,id);SupportTicketStatus old=t.getStatus();t.changeStatus(body.status());tickets.save(t);ticketHistory.save(new SupportTicketHistory(id,"STATUS_CHANGED",old.name(),body.status().name(),body.note(),actor));audit(actor,"SUPPORT_TICKET_STATUS_CHANGED","SUPPORT_TICKET",t.getTicketReference(),old.name(),body.status().name()+"; "+body.note(),request.getRemoteAddr());return ticketView(t);
    }
    @PostMapping("/tickets/{id}/reply") public TicketView reply(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){
        SupportTicket t=ownedTicket(actor,id);t.recordAgentResponse();tickets.save(t);ticketHistory.save(new SupportTicketHistory(id,"AGENT_REPLY",null,null,body.note(),actor));audit(actor,"SUPPORT_TICKET_REPLY_RECORDED","SUPPORT_TICKET",t.getTicketReference(),null,"Agent reply recorded",request.getRemoteAddr());return ticketView(t);
    }
    @PostMapping("/tickets/{id}/request-evidence") public TicketView requestEvidence(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){
        SupportTicket t=ownedTicket(actor,id);ticketHistory.save(new SupportTicketHistory(id,"EVIDENCE_REQUESTED",null,null,body.note(),actor));audit(actor,"SUPPORT_TICKET_EVIDENCE_REQUESTED","SUPPORT_TICKET",t.getTicketReference(),null,body.note(),request.getRemoteAddr());return ticketView(t);
    }
    @PostMapping("/tickets/{id}/escalate") public TicketView escalate(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){
        SupportTicket t=ownedTicket(actor,id);if(t.isEscalated())throw new ConflictException("This ticket is already escalated.");t.escalate(body.note());if(t.getStatus()!=SupportTicketStatus.RESOLVED&&t.getStatus()!=SupportTicketStatus.CLOSED)t.changeStatus(SupportTicketStatus.ESCALATED);tickets.save(t);ticketHistory.save(new SupportTicketHistory(id,"ESCALATED",null,body.note(),body.note(),actor));audit(actor,"SUPPORT_TICKET_ESCALATED","SUPPORT_TICKET",t.getTicketReference(),null,body.note(),request.getRemoteAddr());return ticketView(t);
    }
    @GetMapping("/tickets/{id}/attachments/{evidenceId}") public ResponseEntity<byte[]> ticketAttachment(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@PathVariable UUID evidenceId,jakarta.servlet.http.HttpServletRequest request){ownedTicket(actor,id);SupportTicketEvidence file=ticketEvidence.findById(evidenceId).filter(row->row.getTicketId().equals(id)).orElseThrow(()->new NotFoundException("Ticket attachment not found."));audit(actor,"SUPPORT_EVIDENCE_ACCESSED","SUPPORT_EVIDENCE",file.getId().toString(),null,file.getContentType(),request.getRemoteAddr());return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.getContentType())).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.inline().filename(file.getOriginalFilename()).build().toString()).body(storage.download(file.getStorageKey()));}

    @GetMapping("/complaints") public List<ComplaintView> complaints(@AuthenticationPrincipal UUID actor,@RequestParam(defaultValue="CUSTOMER") String party){
        String selected=party.equalsIgnoreCase("provider")?"PROVIDER":"CUSTOMER";
        List<DisputeCase> rows = disputes.findTop100ByKindOrderByCreatedAtDesc(DisputeKind.COMPLAINT).stream()
                .filter(c->c.getAssignedHandlerId()==null||actor.equals(c.getAssignedHandlerId()))
                .filter(c->selected.equals("CUSTOMER")?c.getOpenedBy().equals(c.getCustomerId()):c.getProviderId()!=null&&c.getOpenedBy().equals(c.getProviderId()))
                .toList();
        return complaintViews(rows);
    }
    @GetMapping("/complaints/{id}") public ComplaintDetail complaint(@AuthenticationPrincipal UUID actor,@PathVariable UUID id){DisputeCase c=ownedComplaint(actor,id);List<BookingEvent> bookingEvents=bookingHistory.findByBookingIdOrderByOccurredAtDesc(c.getBookingId()).stream().map(h->new BookingEvent(h.getPreviousStatus()==null?null:h.getPreviousStatus().name(),h.getNewStatus().name(),h.getReason(),h.getOccurredAt())).toList();return new ComplaintDetail(complaintView(c),disputeHistory.findByDisputeIdOrderByOccurredAtDesc(id).stream().map(h->new Event(h.getEventType(),h.getReason(),h.getActorId(),h.getOccurredAt())).toList(),disputeEvidence.findByDisputeIdOrderByUploadedAtDesc(id).stream().map(e->new Attachment(e.getId(),e.getOriginalFilename(),e.getContentType(),e.getSizeBytes(),e.getUploadedAt())).toList(),bookingEvents);}
    @PostMapping("/complaints/{id}/reply") public ComplaintView complaintReply(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){DisputeCase c=ownedComplaint(actor,id);disputeHistory.save(new DisputeHistory(id,"SUPPORT_REPLY",null,null,body.note(),actor));audit(actor,"SUPPORT_COMPLAINT_REPLY_RECORDED","DISPUTE",c.getCaseReference(),null,"Support communication recorded",request.getRemoteAddr());return complaintView(c);}
    @PostMapping("/complaints/{id}/request-evidence") public ComplaintView complaintEvidence(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){DisputeCase c=ownedComplaint(actor,id);disputeHistory.save(new DisputeHistory(id,"EVIDENCE_REQUESTED",null,null,body.note(),actor));if(c.getStatus()!=DisputeStatus.RESOLVED&&c.getStatus()!=DisputeStatus.CLOSED){c.changeStatus(DisputeStatus.AWAITING_EVIDENCE);disputes.save(c);}audit(actor,"SUPPORT_COMPLAINT_EVIDENCE_REQUESTED","DISPUTE",c.getCaseReference(),null,body.note(),request.getRemoteAddr());return complaintView(c);}
    @PostMapping("/complaints/{id}/escalate") public ComplaintView escalateComplaint(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){DisputeCase c=ownedComplaint(actor,id);disputeHistory.save(new DisputeHistory(id,"ESCALATED",null,"FINANCE_OR_MANAGER_REVIEW",body.note(),actor));audit(actor,"SUPPORT_COMPLAINT_ESCALATED","DISPUTE",c.getCaseReference(),c.getStatus().name(),"Escalated: "+body.note(),request.getRemoteAddr());return complaintView(c);}
    @GetMapping("/complaints/{id}/attachments/{evidenceId}") public ResponseEntity<byte[]> complaintAttachment(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@PathVariable UUID evidenceId,jakarta.servlet.http.HttpServletRequest request){ownedComplaint(actor,id);if(disputeEvidence.findById(evidenceId).filter(file->file.getDisputeId().equals(id)).isEmpty())throw new NotFoundException("Complaint attachment not found.");var file=disputeManagement.previewEvidence(actor,evidenceId,request.getRemoteAddr());return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.inline().filename(file.filename()).build().toString()).body(file.content());}

    @GetMapping("/disputes") public List<DisputeView> disputes(@AuthenticationPrincipal UUID actor){
        List<DisputeCase> rows = disputes.findTop100ByKindOrderByUpdatedAtDesc(DisputeKind.BOOKING_DISPUTE).stream()
                .filter(c->c.getAssignedHandlerId()==null||actor.equals(c.getAssignedHandlerId()))
                .toList();
        return disputeViews(rows);
    }
    @GetMapping("/disputes/{id}") public DisputeDetail dispute(@AuthenticationPrincipal UUID actor,@PathVariable UUID id){DisputeCase c=ownedDispute(actor,id);var booking=bookings.findById(c.getBookingId()).orElseThrow(()->new NotFoundException("Related booking was not found."));PartyView customer=party(c.getCustomerId());PartyView provider=c.getProviderId()==null?null:party(c.getProviderId());BookingView bookingView=new BookingView(booking.getId(),booking.getBookingReference(),booking.getStatus().name(),booking.getScheduledAt(),booking.getBookingValue(),booking.getServiceId());List<BookingEvent> events=bookingHistory.findByBookingIdOrderByOccurredAtDesc(booking.getId()).stream().map(h->new BookingEvent(h.getPreviousStatus()==null?null:h.getPreviousStatus().name(),h.getNewStatus().name(),h.getReason(),h.getOccurredAt())).toList();return new DisputeDetail(disputeView(c),customer,provider,bookingView,disputeEvidence.findByDisputeIdOrderByUploadedAtDesc(id).stream().map(e->new Attachment(e.getId(),e.getOriginalFilename(),e.getContentType(),e.getSizeBytes(),e.getUploadedAt())).toList(),disputeHistory.findByDisputeIdOrderByOccurredAtDesc(id).stream().map(h->new Event(h.getEventType(),h.getReason(),h.getActorId(),h.getOccurredAt())).toList(),events,c.getFinalDecision()==null?null:c.getFinalDecision().name(),c.getDecisionReason());}
    @PostMapping("/disputes/{id}/reply") public DisputeView disputeReply(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){DisputeCase c=ownedDispute(actor,id);disputeHistory.save(new DisputeHistory(id,"SUPPORT_REPLY",null,null,body.note(),actor));audit(actor,"SUPPORT_DISPUTE_REPLY_RECORDED","DISPUTE",c.getCaseReference(),null,"Support communication recorded",request.getRemoteAddr());return disputeView(c);}
    @PostMapping("/disputes/{id}/request-evidence") public DisputeView disputeEvidenceRequest(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){DisputeCase c=ownedDispute(actor,id);if(c.getStatus()==DisputeStatus.RESOLVED||c.getStatus()==DisputeStatus.CLOSED)throw new ConflictException("Final disputes cannot request more evidence.");DisputeStatus old=c.getStatus();c.changeStatus(DisputeStatus.AWAITING_EVIDENCE);disputes.save(c);disputeHistory.save(new DisputeHistory(id,"EVIDENCE_REQUESTED",old.name(),DisputeStatus.AWAITING_EVIDENCE.name(),body.note(),actor));audit(actor,"SUPPORT_DISPUTE_EVIDENCE_REQUESTED","DISPUTE",c.getCaseReference(),old.name(),body.note(),request.getRemoteAddr());return disputeView(c);}
    @PostMapping("/disputes/{id}/escalate") public DisputeView escalateDispute(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){DisputeCase c=ownedDispute(actor,id);if(c.getStatus()==DisputeStatus.RESOLVED||c.getStatus()==DisputeStatus.CLOSED)throw new ConflictException("Final disputes cannot be escalated.");disputeHistory.save(new DisputeHistory(id,"ESCALATED",null,"AUTHORIZED_DECISION_REVIEW",body.note(),actor));audit(actor,"SUPPORT_DISPUTE_ESCALATED","DISPUTE",c.getCaseReference(),c.getStatus().name(),"Authorized decision review: "+body.note(),request.getRemoteAddr());return disputeView(c);}
    @GetMapping("/disputes/{id}/attachments/{evidenceId}") public ResponseEntity<byte[]> disputeAttachment(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@PathVariable UUID evidenceId,jakarta.servlet.http.HttpServletRequest request){ownedDispute(actor,id);if(disputeEvidence.findById(evidenceId).filter(file->file.getDisputeId().equals(id)).isEmpty())throw new NotFoundException("Dispute evidence not found.");var file=disputeManagement.previewEvidence(actor,evidenceId,request.getRemoteAddr());return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType())).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.inline().filename(file.filename()).build().toString()).body(file.content());}

    @GetMapping("/payment-issues") public List<PaymentIssueView> paymentIssues(@RequestParam(required=false)String query){
        String q=query==null?"":query.trim().toLowerCase(Locale.ROOT);
        List<PaymentTransaction> rows = payments.findTop100ByStatusOrderByCreatedAtDesc(PaymentStatus.FAILED).stream()
                .filter(p->q.isBlank()||p.getTransactionId().toLowerCase(Locale.ROOT).contains(q)||(p.getGatewayReference()!=null&&p.getGatewayReference().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        if(rows.isEmpty()) return List.of();
        Set<UUID> bookingIds = rows.stream().map(PaymentTransaction::getBookingId).filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        Map<UUID,String> bookingRefs = new HashMap<>();
        if(!bookingIds.isEmpty()) bookings.findAllById(bookingIds).forEach(b->bookingRefs.put(b.getId(),b.getBookingReference()));
        return rows.stream().map(p->new PaymentIssueView(p.getId(),p.getTransactionId(),p.getBookingId()==null?null:bookingRefs.get(p.getBookingId()),p.getAmount(),p.getCurrency(),p.getPaymentMethod(),p.getGateway(),p.getGatewayReference(),p.getFailureReason(),p.getStatus(),p.getCreatedAt())).toList();
    }
    @PostMapping("/payment-issues/{id}/escalate") public PaymentIssueView escalatePayment(@AuthenticationPrincipal UUID actor,@PathVariable UUID id,@Valid @RequestBody NoteBody body,jakarta.servlet.http.HttpServletRequest request){PaymentTransaction p=payments.findById(id).filter(x->x.getStatus()==PaymentStatus.FAILED).orElseThrow(()->new NotFoundException("Failed payment issue not found."));audit(actor,"SUPPORT_PAYMENT_ESCALATED","PAYMENT",p.getTransactionId(),p.getStatus().name(),"Finance review requested: "+body.note(),request.getRemoteAddr());return new PaymentIssueView(p.getId(),p.getTransactionId(),p.getBookingId()==null?null:bookings.findById(p.getBookingId()).map(b->b.getBookingReference()).orElse(null),p.getAmount(),p.getCurrency(),p.getPaymentMethod(),p.getGateway(),p.getGatewayReference(),p.getFailureReason(),p.getStatus(),p.getCreatedAt());}

    private SupportTicket requireTicket(UUID id){return tickets.findById(id).orElseThrow(()->new NotFoundException("Support ticket not found."));}
    private SupportTicket ownedTicket(UUID actor,UUID id){SupportTicket t=requireTicket(id);if(!actor.equals(t.getAssignedAgentId()))throw new ConflictException("This ticket is not assigned to your account.");return t;}
    private DisputeCase ownedComplaint(UUID actor,UUID id){DisputeCase c=disputes.findById(id).filter(x->x.getKind()==DisputeKind.COMPLAINT).orElseThrow(()->new NotFoundException("Complaint not found."));if(c.getAssignedHandlerId()!=null&&!actor.equals(c.getAssignedHandlerId()))throw new ConflictException("This complaint is assigned to another handler.");return c;}
    private DisputeCase ownedDispute(UUID actor,UUID id){DisputeCase c=disputes.findById(id).filter(x->x.getKind()==DisputeKind.BOOKING_DISPUTE).orElseThrow(()->new NotFoundException("Booking dispute not found."));if(c.getAssignedHandlerId()!=null&&!actor.equals(c.getAssignedHandlerId()))throw new ConflictException("This dispute is assigned to another handler.");return c;}
    private List<TicketView> ticketViews(List<SupportTicket> rows){
        if(rows.isEmpty()) return List.of();
        Set<UUID> ticketIds=new HashSet<>(),catIds=new HashSet<>(),prioIds=new HashSet<>(),userIds=new HashSet<>(),bookingIds=new HashSet<>();
        for(SupportTicket t:rows){
            ticketIds.add(t.getId());
            if(t.getCategoryId()!=null) catIds.add(t.getCategoryId());
            if(t.getPriorityId()!=null) prioIds.add(t.getPriorityId());
            if(t.getRequesterId()!=null) userIds.add(t.getRequesterId());
            if(t.getAssignedAgentId()!=null) userIds.add(t.getAssignedAgentId());
            if(t.getBookingId()!=null) bookingIds.add(t.getBookingId());
        }
        Map<UUID,SupportCategory> catMap=new HashMap<>();if(!catIds.isEmpty())categories.findAllById(catIds).forEach(c->catMap.put(c.getId(),c));
        Map<UUID,SupportPriority> prioMap=new HashMap<>();if(!prioIds.isEmpty())priorities.findAllById(prioIds).forEach(p->prioMap.put(p.getId(),p));
        Map<UUID,UserAccount> userMap=new HashMap<>();if(!userIds.isEmpty())users.findAllById(userIds).forEach(u->userMap.put(u.getId(),u));
        Map<UUID,String> bookingRefs=new HashMap<>();if(!bookingIds.isEmpty())bookings.findAllById(bookingIds).forEach(b->bookingRefs.put(b.getId(),b.getBookingReference()));
        Map<UUID,List<Attachment>> evMap=new HashMap<>();
        ticketEvidence.findByTicketIdInOrderByUploadedAtAsc(ticketIds).forEach(e->evMap.computeIfAbsent(e.getTicketId(),k->new ArrayList<>()).add(new Attachment(e.getId(),e.getOriginalFilename(),e.getContentType(),e.getSizeBytes(),e.getUploadedAt())));
        Map<UUID,List<Event>> histMap=new HashMap<>();
        ticketHistory.findByTicketIdInOrderByOccurredAtDesc(ticketIds).forEach(h->histMap.computeIfAbsent(h.getTicketId(),k->new ArrayList<>()).add(new Event(h.getActionType(),h.getReason(),h.getActorId(),h.getOccurredAt())));
        return rows.stream().map(t->{
            var cat=catMap.get(t.getCategoryId());
            var prio=prioMap.get(t.getPriorityId());
            var req=userMap.get(t.getRequesterId());
            var agent=t.getAssignedAgentId()==null?null:userMap.get(t.getAssignedAgentId());
            return new TicketView(t.getId(),t.getTicketReference(),t.getRequesterId(),req==null?"Unknown account":req.getFullName(),req==null?"UNKNOWN":req.getRole().name(),t.getBookingId(),t.getBookingId()==null?null:bookingRefs.get(t.getBookingId()),cat==null?"General":cat.getName(),prio==null?"NORMAL":prio.getName(),t.getSubject(),t.getDescription(),t.getStatus(),t.isEscalated(),t.getAssignedAgentId(),agent==null?null:agent.getFullName(),t.getCreatedAt(),t.getUpdatedAt(),evMap.getOrDefault(t.getId(),List.of()),histMap.getOrDefault(t.getId(),List.of()));
        }).toList();
    }
    private TicketView ticketView(SupportTicket t){return ticketViews(List.of(t)).get(0);}
    private List<ComplaintView> complaintViews(List<DisputeCase> rows){
        if(rows.isEmpty()) return List.of();
        Set<UUID> disputeIds=new HashSet<>(),userIds=new HashSet<>(),bookingIds=new HashSet<>();
        for(DisputeCase c:rows){disputeIds.add(c.getId());if(c.getOpenedBy()!=null)userIds.add(c.getOpenedBy());if(c.getBookingId()!=null)bookingIds.add(c.getBookingId());}
        Map<UUID,String> userNames=new HashMap<>();if(!userIds.isEmpty())users.findAllById(userIds).forEach(u->userNames.put(u.getId(),u.getFullName()));
        Map<UUID,String> bookingRefs=new HashMap<>();if(!bookingIds.isEmpty())bookings.findAllById(bookingIds).forEach(b->bookingRefs.put(b.getId(),b.getBookingReference()));
        Map<UUID,Long> evCounts=new HashMap<>();disputeEvidence.findByDisputeIdIn(disputeIds).forEach(e->evCounts.merge(e.getDisputeId(),1L,Long::sum));
        return rows.stream().map(c->new ComplaintView(c.getId(),c.getCaseReference(),c.getOpenedBy().equals(c.getProviderId())?"PROVIDER":"CUSTOMER",userNames.getOrDefault(c.getOpenedBy(),"Unknown account"),c.getBookingId(),bookingRefs.get(c.getBookingId()),c.getCategory(),c.getDescription(),c.getStatus(),c.getAssignedHandlerId(),c.getCreatedAt(),c.getUpdatedAt(),evCounts.getOrDefault(c.getId(),0L))).toList();
    }
    private ComplaintView complaintView(DisputeCase c){return complaintViews(List.of(c)).get(0);}
    private PartyView party(UUID id){UserAccount user=users.findById(id).orElse(null);return new PartyView(id,user==null?"Unknown account":user.getFullName(),user==null?"UNKNOWN":user.getRole().name());}
    private List<DisputeView> disputeViews(List<DisputeCase> rows){
        if(rows.isEmpty()) return List.of();
        Set<UUID> disputeIds=new HashSet<>(),userIds=new HashSet<>(),bookingIds=new HashSet<>();
        for(DisputeCase c:rows){disputeIds.add(c.getId());if(c.getCustomerId()!=null)userIds.add(c.getCustomerId());if(c.getProviderId()!=null)userIds.add(c.getProviderId());if(c.getAssignedHandlerId()!=null)userIds.add(c.getAssignedHandlerId());if(c.getBookingId()!=null)bookingIds.add(c.getBookingId());}
        Map<UUID,UserAccount> userMap=new HashMap<>();if(!userIds.isEmpty())users.findAllById(userIds).forEach(u->userMap.put(u.getId(),u));
        Map<UUID,String> bookingRefs=new HashMap<>();if(!bookingIds.isEmpty())bookings.findAllById(bookingIds).forEach(b->bookingRefs.put(b.getId(),b.getBookingReference()));
        Map<UUID,Long> evCounts=new HashMap<>();disputeEvidence.findByDisputeIdIn(disputeIds).forEach(e->evCounts.merge(e.getDisputeId(),1L,Long::sum));
        java.util.function.Function<UUID,PartyView> toParty=id->{var u=userMap.get(id);return new PartyView(id,u==null?"Unknown account":u.getFullName(),u==null?"UNKNOWN":u.getRole().name());};
        return rows.stream().map(c->new DisputeView(c.getId(),c.getCaseReference(),c.getKind().name(),c.getStatus().name(),c.getCategory(),c.getDescription(),c.getBookingId(),bookingRefs.get(c.getBookingId()),toParty.apply(c.getCustomerId()),c.getProviderId()==null?null:toParty.apply(c.getProviderId()),c.getAssignedHandlerId(),c.getAssignedHandlerId()==null?null:toParty.apply(c.getAssignedHandlerId()).name(),evCounts.getOrDefault(c.getId(),0L),c.getCreatedAt(),c.getUpdatedAt())).toList();
    }
    private DisputeView disputeView(DisputeCase c){return disputeViews(List.of(c)).get(0);}
    private void audit(UUID actor,String action,String type,String id,String old,String next,String remote){audits.save(new AdminAuditRecord(actor,action,type,id,old,next,remote));}
    public record NoteBody(@NotBlank @Size(max=1500) String note){}
    public record StatusBody(@NotNull SupportTicketStatus status,@NotBlank @Size(max=1500) String note){}
    public record Attachment(UUID id,String filename,String contentType,long sizeBytes,Instant uploadedAt){}
    public record Event(String type,String note,UUID actorId,Instant occurredAt){}
    public record BookingEvent(String previousStatus,String status,String note,Instant occurredAt){}
    public record TicketView(UUID id,String ticketId,UUID requesterId,String requesterName,String requesterRole,UUID bookingId,String bookingReference,String category,String priority,String subject,String description,SupportTicketStatus status,boolean escalated,UUID assignedAgentId,String assignedAgentName,Instant createdAt,Instant updatedAt,List<Attachment> attachments,List<Event> history){}
    public record ComplaintView(UUID id,String reference,String reporterRole,String reporterName,UUID bookingId,String bookingReference,String category,String description,DisputeStatus status,UUID assignedAgentId,Instant createdAt,Instant updatedAt,long attachmentCount){}
    public record ComplaintDetail(ComplaintView complaint,List<Event> history,List<Attachment> attachments,List<BookingEvent> bookingHistory){}
    public record PartyView(UUID id,String name,String role){}
    public record BookingView(UUID id,String reference,String status,Instant scheduledAt,java.math.BigDecimal bookingValue,UUID serviceId){}
    public record DisputeView(UUID id,String reference,String kind,String status,String category,String description,UUID bookingId,String bookingReference,PartyView customer,PartyView provider,UUID assignedHandlerId,String assignedHandlerName,long evidenceCount,Instant createdAt,Instant updatedAt){}
    public record DisputeDetail(DisputeView dispute,PartyView customer,PartyView provider,BookingView booking,List<Attachment> evidence,List<Event> communicationHistory,List<BookingEvent> bookingHistory,String finalDecision,String decisionReason){}
    public record PaymentIssueView(UUID id,String transactionId,String bookingReference,java.math.BigDecimal amount,String currency,String method,String gateway,String gatewayReference,String failureReason,PaymentStatus status,Instant createdAt){}
}
