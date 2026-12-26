package com.bashabondhu.workspace.service_manager;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.domain.ManagerPermission;
import com.bashabondhu.admin.domain.ManagerProfile;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.admin.persistence.ManagerProfileRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.commission.domain.CommissionLedgerEntry;
import com.bashabondhu.commission.persistence.CommissionLedgerRepository;
import com.bashabondhu.dispute.domain.DisputeCase;
import com.bashabondhu.dispute.domain.DisputeEvidence;
import com.bashabondhu.dispute.persistence.DisputeCaseRepository;
import com.bashabondhu.dispute.persistence.DisputeEvidenceRepository;
import com.bashabondhu.dispute.application.DisputeManagementService;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.promotion.domain.Promotion;
import com.bashabondhu.promotion.persistence.PromotionRepository;
import com.bashabondhu.refund.domain.RefundRequest;
import com.bashabondhu.refund.persistence.RefundEvidenceRepository;
import com.bashabondhu.refund.persistence.RefundRequestRepository;
import com.bashabondhu.refund.application.RefundAdminService;
import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.workspace.service_manager.ServiceManagerControlViews.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServiceManagerControlService {
    private static final ZoneId BD = ZoneId.of("Asia/Dhaka");
    private static final Set<BookingStatus> COMPLETED = Set.of(BookingStatus.COMPLETED, BookingStatus.CUSTOMER_CONFIRMED, BookingStatus.CLOSED);
    private final ManagerProfileRepository profiles;
    private final ServiceCategoryRepository categories;
    private final ServiceOfferingRepository services;
    private final LocationRepository locations;
    private final BookingRepository bookings;
    private final UserAccountRepository users;
    private final DisputeCaseRepository disputes;
    private final DisputeEvidenceRepository disputeEvidence;
    private final DisputeManagementService disputeManagement;
    private final RefundRequestRepository refunds;
    private final RefundEvidenceRepository refundEvidence;
    private final RefundAdminService refundAdminService;
    private final CommissionLedgerRepository commissions;
    private final PromotionRepository promotions;
    private final CustomerReviewRepository reviews;
    private final AdminAuditRepository audits;

    public ServiceManagerControlService(ManagerProfileRepository profiles, ServiceCategoryRepository categories,
            ServiceOfferingRepository services, LocationRepository locations, BookingRepository bookings,
            UserAccountRepository users, DisputeCaseRepository disputes, DisputeEvidenceRepository disputeEvidence,
            DisputeManagementService disputeManagement, RefundRequestRepository refunds,
            RefundEvidenceRepository refundEvidence,
            RefundAdminService refundAdminService,
            CommissionLedgerRepository commissions, PromotionRepository promotions,
            CustomerReviewRepository reviews, AdminAuditRepository audits) {
        this.profiles=profiles; this.categories=categories; this.services=services; this.locations=locations;
        this.bookings=bookings; this.users=users; this.disputes=disputes; this.disputeEvidence=disputeEvidence;
        this.disputeManagement=disputeManagement; this.refunds=refunds; this.refundEvidence=refundEvidence; this.refundAdminService=refundAdminService;
        this.commissions=commissions; this.promotions=promotions;
        this.reviews=reviews; this.audits=audits;
    }

    @Transactional(readOnly=true)
    public List<ComplaintRow> complaints(UUID managerId) {
        Scope s=scope(managerId,ManagerPermission.COMPLAINTS_VIEW);
        Set<UUID> bookingIds=bookingIds(s);
        Map<UUID,String> refs=bookingRefs(s);
        return bookingIds.isEmpty()?List.of():disputes.findByBookingIdIn(bookingIds).stream()
                .sorted(Comparator.comparing(DisputeCase::getCreatedAt,Comparator.reverseOrder()))
                .map(c->new ComplaintRow(c.getId(),c.getCaseReference(),refs.get(c.getBookingId()),c.getCategory(),c.getStatus().name(),
                        c.getAssignedHandlerId(),c.getAssignedHandlerId()==null?null:userName(c.getAssignedHandlerId()),c.getCreatedAt(),c.getDescription()))
                .toList();
    }

    @Transactional(readOnly=true)
    public List<SupportAgentOption> supportAgents(UUID managerId) {
        scope(managerId,ManagerPermission.COMPLAINTS_ASSIGN);
        return users.findAll().stream().filter(u->u.getRole()==Role.SUPPORT_AGENT&&u.getStatus()==AccountStatus.ACTIVE)
                .map(u->new SupportAgentOption(u.getId(),u.getFullName(),u.getEmail()))
                .sorted(Comparator.comparing(SupportAgentOption::name,String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @Transactional
    public com.bashabondhu.dispute.api.DisputeDtos.Detail complaintDetails(UUID managerId,UUID complaintId,String remote) {
        Scope s=scope(managerId,ManagerPermission.COMPLAINTS_VIEW);
        if(disputes.findById(complaintId).filter(c->bookingIds(s).contains(c.getBookingId())).isEmpty())
            throw new NoSuchElementException("Complaint is not in your assigned scope.");
        return disputeManagement.detail(managerId,complaintId,remote);
    }

    @Transactional(noRollbackFor=RuntimeException.class)
    public com.bashabondhu.dispute.application.DisputeManagementService.EvidencePreview previewComplaintEvidence(UUID managerId,UUID evidenceId,String remote) {
        Scope s=scope(managerId,ManagerPermission.COMPLAINTS_VIEW);
        DisputeEvidence evidence=disputeEvidence.findById(evidenceId).orElseThrow(()->new NoSuchElementException("Complaint evidence not found."));
        if(disputes.findById(evidence.getDisputeId()).filter(c->bookingIds(s).contains(c.getBookingId())).isEmpty())
            throw new NoSuchElementException("Complaint evidence is outside your assigned scope.");
        return disputeManagement.previewEvidence(managerId,evidenceId,remote);
    }

    @Transactional
    public void assignComplaint(UUID managerId,UUID complaintId,UUID handlerId,String reason,String remote) {
        Scope s=scope(managerId,ManagerPermission.COMPLAINTS_ASSIGN);
        DisputeCase item=disputes.findById(complaintId).filter(c->bookingIds(s).contains(c.getBookingId()))
                .orElseThrow(()->new NoSuchElementException("Complaint is not in your assigned scope."));
        UserAccount handler=users.findById(handlerId).filter(u->u.getRole()==Role.SUPPORT_AGENT&&u.getStatus()==AccountStatus.ACTIVE)
                .orElseThrow(()->new IllegalArgumentException("Select an active support agent."));
        UUID previous=item.getAssignedHandlerId(); item.assign(handlerId);
        audits.save(new AdminAuditRecord(managerId,"MANAGER_COMPLAINT_ASSIGNED","DISPUTE",item.getCaseReference(),
                previous==null?null:previous.toString(),handlerId+"; reason="+reason.trim(),remote));
    }

    @Transactional
    public void complaintNote(UUID managerId,UUID complaintId,String note,String remote) {
        Scope s=scope(managerId,ManagerPermission.COMPLAINTS_NOTE);
        DisputeCase item=disputes.findById(complaintId).filter(c->bookingIds(s).contains(c.getBookingId()))
                .orElseThrow(()->new NoSuchElementException("Complaint is not in your assigned scope."));
        audits.save(new AdminAuditRecord(managerId,"MANAGER_COMPLAINT_INTERNAL_NOTE","DISPUTE",item.getCaseReference(),null,note.trim(),remote));
    }

    @Transactional
    public void escalateComplaint(UUID managerId,UUID complaintId,String reason,String remote) {
        Scope s=scope(managerId,ManagerPermission.COMPLAINTS_ESCALATE);
        DisputeCase item=disputes.findById(complaintId).filter(c->bookingIds(s).contains(c.getBookingId()))
                .orElseThrow(()->new NoSuchElementException("Complaint is not in your assigned scope."));
        audits.save(new AdminAuditRecord(managerId,"MANAGER_DISPUTE_ESCALATED","DISPUTE",item.getCaseReference(),null,reason.trim(),remote));
    }

    @Transactional
    public List<RefundRow> refundRequests(UUID managerId,String remote) {
        Scope s=scope(managerId,ManagerPermission.REFUNDS_VIEW);
        Map<UUID,String> refs=bookingRefs(s); Set<UUID> ids=refs.keySet();
        return refunds.findAll().stream().filter(r->r.getBookingId()!=null&&ids.contains(r.getBookingId()))
                .sorted(Comparator.comparing(RefundRequest::getCreatedAt,Comparator.reverseOrder()))
                .map(r->new RefundRow(r.getId(),r.getRefundReference(),refs.get(r.getBookingId()),r.getStatus().name(),r.getAmount(),
                        r.getCurrency(),r.getRequestReason(),r.getDisputeReference(),r.getDisputeResolutionSummary(),
                        refundAdminService.evidenceList(managerId,r.getId(),remote).stream()
                                .map(e->new RefundEvidenceRow(e.id(),e.filename(),e.contentType(),e.uploadedAt())).toList(),r.getCreatedAt())).toList();
    }

    @Transactional(noRollbackFor=RuntimeException.class)
    public RefundAdminService.EvidencePreview previewRefundEvidence(UUID managerId,UUID evidenceId,String remote) {
        Scope s=scope(managerId,ManagerPermission.REFUNDS_VIEW);
        var evidence=refundEvidence.findById(evidenceId).orElseThrow(()->new NoSuchElementException("Refund evidence not found."));
        RefundRequest refund=refunds.findById(evidence.getRefundId()).filter(r->r.getBookingId()!=null&&bookingRefs(s).containsKey(r.getBookingId()))
                .orElseThrow(()->new NoSuchElementException("Refund evidence is outside your assigned scope."));
        return refundAdminService.previewEvidence(managerId,evidenceId,remote);
    }

    @Transactional
    public void recommendRefund(UUID managerId,UUID refundId,String recommendation,String reason,String remote) {
        Scope s=scope(managerId,ManagerPermission.REFUNDS_RECOMMEND);
        Map<UUID,String> refs=bookingRefs(s);
        RefundRequest item=refunds.findById(refundId).filter(r->r.getBookingId()!=null&&refs.containsKey(r.getBookingId()))
                .orElseThrow(()->new NoSuchElementException("Refund is not in your assigned scope."));
        audits.save(new AdminAuditRecord(managerId,"MANAGER_REFUND_RECOMMENDATION","REFUND",item.getRefundReference(),
                item.getStatus().name(),recommendation+"; reason="+reason.trim(),remote));
    }

    @Transactional
    public void escalateRefund(UUID managerId,UUID refundId,String reason,String remote) {
        Scope s=scope(managerId,ManagerPermission.REFUNDS_ESCALATE);
        RefundRequest item=refunds.findById(refundId).filter(r->r.getBookingId()!=null&&bookingRefs(s).containsKey(r.getBookingId()))
                .orElseThrow(()->new NoSuchElementException("Refund is not in your assigned scope."));
        audits.save(new AdminAuditRecord(managerId,"MANAGER_REFUND_ESCALATED","REFUND",item.getRefundReference(),null,reason.trim(),remote));
    }

    @Transactional(readOnly=true)
    public List<ProviderPerformance> performance(UUID managerId) {
        Scope s=scope(managerId,ManagerPermission.PROVIDER_PERFORMANCE_VIEW);
        List<Booking> rows=scopeBookings(s);
        Set<UUID> providers=rows.stream().map(Booking::getProviderId).filter(Objects::nonNull).collect(Collectors.toSet());
        if(providers.isEmpty())return List.of();
        Map<UUID,List<Booking>> byProvider=rows.stream().filter(b->b.getProviderId()!=null).collect(Collectors.groupingBy(Booking::getProviderId));
        Map<UUID,Double> rating=new HashMap<>();
        reviews.findByProviderIdInAndVisibility(providers.stream().toList(),ReviewVisibility.PUBLISHED).stream()
                .filter(r->s.serviceIds().contains(r.getServiceId())).collect(Collectors.groupingBy(CustomerReview::getProviderId))
                .forEach((id,list)->rating.put(id,list.stream().mapToInt(CustomerReview::getRating).average().orElse(0)));
        Map<UUID,Long> complaintCounts=disputes.findByBookingIdIn(rows.stream().map(Booking::getId).collect(Collectors.toSet())).stream()
                .filter(d->d.getProviderId()!=null).collect(Collectors.groupingBy(DisputeCase::getProviderId,Collectors.counting()));
        record Interim(UUID id,String name,long done,double cancel,double rating,long complaints){}
        List<Interim> interim=providers.stream().map(id->{List<Booking> bs=byProvider.getOrDefault(id,List.of());long cancelled=bs.stream().filter(b->b.getStatus()==BookingStatus.CANCELLED).count();
            long done=bs.stream().filter(b->COMPLETED.contains(b.getStatus())).count();return new Interim(id,userName(id),done,bs.isEmpty()?0:cancelled*100.0/bs.size(),rating.getOrDefault(id,0.0),complaintCounts.getOrDefault(id,0L));})
                .sorted(Comparator.comparingLong(Interim::done).reversed().thenComparing(Interim::name,String.CASE_INSENSITIVE_ORDER)).toList();
        List<ProviderPerformance> out=new ArrayList<>();for(int i=0;i<interim.size();i++){Interim x=interim.get(i);out.add(new ProviderPerformance(x.id(),x.name(),x.done(),round(x.cancel()),round(x.rating()),x.complaints(),null,i+1));}return out;
    }

    @Transactional(readOnly=true)
    public RevenueSummary revenue(UUID managerId) {
        Scope s=scope(managerId,ManagerPermission.REVENUE_REPORT_VIEW); List<Booking> bs=scopeBookings(s);
        Set<UUID> bookingIds=bs.stream().map(Booking::getId).collect(Collectors.toSet());
        List<CommissionLedgerEntry> ledger=commissions.findAll().stream().filter(e->bookingIds.contains(e.getBookingId())&&"BDT".equals(e.getCurrency())).toList();
        BigDecimal bookingValue=bs.stream().map(Booking::getBookingValue).filter(Objects::nonNull).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal completed=ledger.stream().map(CommissionLedgerEntry::getGrossAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal commission=ledger.stream().map(CommissionLedgerEntry::getCommissionAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal refund=refunds.findAll().stream().filter(r->bookingIds.contains(r.getBookingId())&&"BDT".equals(r.getCurrency()))
                .filter(r->r.getStatus()==com.bashabondhu.refund.domain.RefundStatus.COMPLETED).map(RefundRequest::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        List<MonthlyRevenue> monthly=new ArrayList<>();YearMonth now=YearMonth.now(BD);
        for(int back=5;back>=0;back--){YearMonth month=now.minusMonths(back);List<CommissionLedgerEntry> items=ledger.stream().filter(e->YearMonth.from(e.getRecordedAt().atZone(BD)).equals(month)).toList();
            monthly.add(new MonthlyRevenue(month.toString(),items.stream().map(CommissionLedgerEntry::getGrossAmount).reduce(BigDecimal.ZERO,BigDecimal::add),items.stream().map(CommissionLedgerEntry::getCommissionAmount).reduce(BigDecimal.ZERO,BigDecimal::add)));}
        // Payout records are provider-wide and have no booking/location key. Returning them here
        // would leak amounts from outside this manager's region, so keep the scoped field unavailable.
        return new RevenueSummary("BDT",bookingValue,completed,commission,refund,null,monthly);
    }

    @Transactional(readOnly=true)
    public List<PromotionRow> promotions(UUID managerId) {
        Scope s=scope(managerId,ManagerPermission.PROMOTIONS_VIEW); LocalDate today=LocalDate.now(BD);
        Map<UUID,String> serviceNames=services.findAllById(s.serviceIds()).stream().collect(Collectors.toMap(ServiceOffering::getId,ServiceOffering::getName));
        Map<UUID,String> locationNames=locations.findAllById(s.locations()).stream().collect(Collectors.toMap(LocationNode::getId,LocationNode::getName));
        return promotions.findAll().stream().filter(p->p.getEligibleServiceIds().isEmpty()||p.getEligibleServiceIds().stream().anyMatch(s.serviceIds()::contains))
                .filter(p->p.getEligibleLocationIds().isEmpty()||p.getEligibleLocationIds().stream().anyMatch(s.locations()::contains))
                .sorted(Comparator.comparing(Promotion::getExpiresOn)).map(p->new PromotionRow(p.getId(),p.getCode(),p.getName(),p.getDiscountType().name(),p.getDiscountAmount(),p.getStartsOn(),p.getExpiresOn(),
                        p.isActive()&&!today.isBefore(p.getStartsOn())&&!today.isAfter(p.getExpiresOn()),p.getEligibleServiceIds().stream().filter(serviceNames::containsKey).map(serviceNames::get).toList(),
                        p.getEligibleLocationIds().stream().filter(locationNames::containsKey).map(locationNames::get).toList(),"Coupon usage is not yet broken down by assigned region." )).toList();
    }

    @Transactional
    public void requestCampaign(UUID managerId,ServiceManagerControlController.CampaignRequest request,String remote) {
        Scope s=scope(managerId,ManagerPermission.PROMOTION_REQUEST);
        List<UUID> serviceIds=request.serviceIds()==null||request.serviceIds().isEmpty()?s.serviceIds().stream().toList():request.serviceIds();
        List<UUID> locationIds=request.locationIds()==null||request.locationIds().isEmpty()?s.locations().stream().toList():request.locationIds();
        if(serviceIds.isEmpty()||!s.serviceIds().containsAll(serviceIds))throw new IllegalArgumentException("Campaign services must be within your manager scope.");
        if(locationIds.isEmpty()||!s.locations().containsAll(locationIds))throw new IllegalArgumentException("Campaign locations must be within your manager scope.");
        if(request.requestedStart()==null||request.requestedEnd()==null||request.requestedEnd().isBefore(request.requestedStart()))throw new IllegalArgumentException("Enter a valid campaign date range.");
        if(request.requestedStart().isBefore(LocalDate.now(BD)))throw new IllegalArgumentException("Campaign start date cannot be in the past.");
        audits.save(new AdminAuditRecord(managerId,"MANAGER_LOCAL_PROMOTION_REQUESTED","PROMOTION",request.title().trim(),null,
                "details="+request.details().trim()+"; services="+serviceIds+"; locations="+locationIds+"; dates="+request.requestedStart()+".."+request.requestedEnd()+"; reason="+request.reason().trim(),remote));
    }

    private Scope scope(UUID managerId,ManagerPermission permission) {
        ManagerProfile profile=profiles.findById(managerId).orElseThrow(()->new AccessDeniedException("Manager assignment is missing."));
        if(!profile.getPermissions().contains(permission))throw new AccessDeniedException("This manager action is not assigned to your account.");
        List<ServiceCategory> all=categories.findAll();Map<UUID,ServiceCategory> byId=all.stream().collect(Collectors.toMap(ServiceCategory::getId,x->x));
        Set<String> assigned=profile.getCategorySlugs().stream().map(x->x.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        Set<String> slugs=all.stream().filter(c->assigned.contains(c.getSlug().toLowerCase(Locale.ROOT))||(c.getParentId()!=null&&Optional.ofNullable(byId.get(c.getParentId())).map(p->assigned.contains(p.getSlug().toLowerCase(Locale.ROOT))).orElse(false))).map(c->c.getSlug().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        Set<UUID> serviceIds=services.findAll().stream().filter(x->slugs.contains(x.getCategorySlug().toLowerCase(Locale.ROOT))).map(ServiceOffering::getId).collect(Collectors.toSet());
        List<LocationNode> allLocations=locations.findAll();Map<UUID,LocationNode> byLocation=allLocations.stream().collect(Collectors.toMap(LocationNode::getId,x->x));
        Set<UUID> divisions=allLocations.stream().filter(x->x.getLevel()==LocationLevel.DIVISION&&profile.getRegions().stream().anyMatch(code->code.equalsIgnoreCase(x.getCode()))).map(LocationNode::getId).collect(Collectors.toSet());
        Set<UUID> scoped=allLocations.stream().filter(x->{LocationNode at=x;while(at!=null){if(divisions.contains(at.getId()))return true;at=at.getParentId()==null?null:byLocation.get(at.getParentId());}return false;}).map(LocationNode::getId).collect(Collectors.toSet());
        return new Scope(serviceIds,scoped);
    }
    private List<Booking> scopeBookings(Scope s){return s.locations().isEmpty()||s.serviceIds().isEmpty()?List.of():bookings.findByLocationIdInAndServiceIdIn(s.locations(),s.serviceIds());}
    private Set<UUID> bookingIds(Scope s){return scopeBookings(s).stream().map(Booking::getId).collect(Collectors.toSet());}
    private Map<UUID,String> bookingRefs(Scope s){return scopeBookings(s).stream().collect(Collectors.toMap(Booking::getId,Booking::getBookingReference));}
    private String userName(UUID id){return users.findById(id).map(UserAccount::getFullName).orElse("Unavailable account");}
    private static double round(double value){return Math.round(value*100.0)/100.0;}
    private record Scope(Set<UUID> serviceIds,Set<UUID> locations){}
}
