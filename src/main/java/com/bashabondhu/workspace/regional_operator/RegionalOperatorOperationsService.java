package com.bashabondhu.workspace.regional_operator;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.dispute.domain.DisputeCase;
import com.bashabondhu.dispute.domain.DisputeStatus;
import com.bashabondhu.dispute.persistence.DisputeCaseRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.domain.ProviderPublicProfile;
import com.bashabondhu.provider.domain.ProviderServiceCapability;
import com.bashabondhu.provider.persistence.ProviderPublicProfileRepository;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegionalOperatorOperationsService {
    private static final Set<BookingStatus> DONE = Set.of(BookingStatus.COMPLETED, BookingStatus.CUSTOMER_CONFIRMED, BookingStatus.CLOSED);
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverage;
    private final ProviderAreaAvailabilityRepository providerAreas;
    private final ProviderServiceCapabilityRepository capabilities;
    private final ServiceOfferingRepository services;
    private final ProviderPublicProfileRepository profiles;
    private final UserAccountRepository users;
    private final BookingRepository bookings;
    private final DisputeCaseRepository disputes;
    private final CustomerReviewRepository reviews;
    private final AdminAuditRepository audits;

    public RegionalOperatorOperationsService(LocationRepository locations, ServiceAreaCoverageRepository coverage,
            ProviderAreaAvailabilityRepository providerAreas, ProviderServiceCapabilityRepository capabilities,
            ServiceOfferingRepository services, ProviderPublicProfileRepository profiles, UserAccountRepository users,
            BookingRepository bookings, DisputeCaseRepository disputes, CustomerReviewRepository reviews,
            AdminAuditRepository audits) {
        this.locations=locations; this.coverage=coverage; this.providerAreas=providerAreas; this.capabilities=capabilities;
        this.services=services; this.profiles=profiles; this.users=users; this.bookings=bookings;
        this.disputes=disputes; this.reviews=reviews; this.audits=audits;
    }

    @Transactional(readOnly=true)
    public List<RegionalOperatorOperationsView.LocationRow> locations(UUID actor) {
        Scope s=scope(actor); Map<UUID,LocationNode> nodes=s.nodes;
        Map<UUID,ServiceAreaCoverage> cover=s.coverage.stream().collect(Collectors.toMap(ServiceAreaCoverage::getLocationId,x->x,(a,b)->a));
        Map<UUID,Long> bookingCounts=s.bookings.stream().collect(Collectors.groupingBy(Booking::getLocationId,Collectors.counting()));
        Map<UUID,Long> providerCounts=availableProviderCounts(s);
        return s.nodes.values().stream().filter(n->s.locationIds.contains(n.getId()))
                .sorted(Comparator.comparing((LocationNode n)->n.getLevel().ordinal()).thenComparing(LocationNode::getName,String.CASE_INSENSITIVE_ORDER))
                .map(n->{ServiceAreaCoverage c=cover.get(n.getId());return new RegionalOperatorOperationsView.LocationRow(n.getId(),n.getParentId(),n.getName(),locationPath(n,s.nodes),n.getCode(),n.getLevel().name(),n.isActive(),c==null?"NOT_CONFIGURED":c.getStatus().name(),bookingCounts.getOrDefault(n.getId(),0L),providerCounts.getOrDefault(n.getId(),0L));}).toList();
    }

    @Transactional(readOnly=true)
    public List<RegionalOperatorOperationsView.BookingRow> bookings(UUID actor, UUID districtId, UUID serviceId, String status, boolean delayed) {
        Scope s=scope(actor); Set<UUID> locs=descendantsAtLevel(districtId,LocationLevel.DISTRICT,s);
        List<Booking> rows=s.bookings.stream().filter(b->locs.contains(b.getLocationId()))
                .filter(b->serviceId==null||b.getServiceId().equals(serviceId))
                .filter(b->status==null||status.isBlank()||b.getStatus().name().equalsIgnoreCase(status))
                .filter(b->!delayed||isDelayed(b)).sorted(Comparator.comparing(Booking::getScheduledAt).reversed()).limit(500).toList();
        Map<UUID,String> serviceNames=serviceNames(); Map<UUID,String> locationNames=locationNames(s);
        Map<UUID,String> providerNames=userNames(rows.stream().map(Booking::getProviderId).filter(Objects::nonNull).collect(Collectors.toSet()));
        return rows.stream().map(b->new RegionalOperatorOperationsView.BookingRow(b.getId(),b.getServiceId().toString(),b.getBookingReference(),serviceNames.getOrDefault(b.getServiceId(),"Service"),locationNames.getOrDefault(b.getLocationId(),"Assigned area"),b.getStatus().name(),b.getScheduledAt(),b.getBookingValue(),providerNames.getOrDefault(b.getProviderId(),"Unassigned"),isDelayed(b))).toList();
    }

    @Transactional(readOnly=true)
    public List<RegionalOperatorOperationsView.ProviderRow> providers(UUID actor) {
        Scope s=scope(actor);
        Map<UUID,Set<UUID>> areasByProvider=s.allProviderAreas.stream().filter(a->s.locationIds.contains(a.getLocationId()))
                .collect(Collectors.groupingBy(ProviderAreaAvailability::getProviderId,Collectors.mapping(ProviderAreaAvailability::getLocationId,Collectors.toSet())));
        Set<UUID> providerIds=areasByProvider.keySet(); Map<UUID,UserAccount> accounts=users.findAllById(providerIds).stream().collect(Collectors.toMap(UserAccount::getId,u->u));
        Map<UUID,ProviderPublicProfile> publicProfiles=profiles.findAllById(providerIds).stream().collect(Collectors.toMap(ProviderPublicProfile::getProviderId,p->p));
        Map<UUID,String> names=locationNames(s); Map<UUID,String> serviceNames=serviceNames();
        Map<UUID,Set<String>> serviceByProvider=s.providerCapabilities.stream().filter(c->providerIds.contains(c.getProviderId())&&c.getStatus()==ProviderCapabilityStatus.APPROVED&&c.isEnabled())
                .collect(Collectors.groupingBy(ProviderServiceCapability::getProviderId,Collectors.mapping(c->serviceNames.getOrDefault(c.getServiceId(),"Service"),Collectors.toSet())));
        Map<UUID,Long> completed=s.bookings.stream().filter(b->b.getProviderId()!=null&&DONE.contains(b.getStatus())).collect(Collectors.groupingBy(Booking::getProviderId,Collectors.counting()));
        Set<UUID> available=s.allProviderAreas.stream().filter(a->s.locationIds.contains(a.getLocationId())&&a.isAvailable()).map(ProviderAreaAvailability::getProviderId).collect(Collectors.toSet());
        return providerIds.stream().map(id->{UserAccount u=accounts.get(id);ProviderPublicProfile p=publicProfiles.get(id);String verification=u==null?"UNKNOWN":switch(u.getStatus()){case ACTIVE->"VERIFIED";case INACTIVE->"REJECTED";case SUSPENDED,DELETED->"SUSPENDED";case PENDING_VERIFICATION->"PENDING";};return new RegionalOperatorOperationsView.ProviderRow(id,p!=null&&p.getDisplayName()!=null?p.getDisplayName():u==null?"Provider":u.getFullName(),u==null?"UNKNOWN":u.getStatus().name(),verification,available.contains(id),completed.getOrDefault(id,0L),serviceByProvider.getOrDefault(id,Set.of()).stream().sorted().toList(),areasByProvider.get(id).stream().map(names::get).filter(Objects::nonNull).sorted().toList());}).sorted(Comparator.comparing(RegionalOperatorOperationsView.ProviderRow::name,String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @Transactional(readOnly=true)
    public List<RegionalOperatorOperationsView.CoverageRow> coverage(UUID actor) {
        Scope s=scope(actor); Map<UUID,String> names=locationNames(s);Map<UUID,Long> providerCounts=availableProviderCounts(s);
        Map<UUID,List<Booking>> byLocation=s.bookings.stream().collect(Collectors.groupingBy(Booking::getLocationId));
        Map<UUID,ServiceAreaCoverage> cover=s.coverage.stream().collect(Collectors.toMap(ServiceAreaCoverage::getLocationId,c->c,(a,b)->a));
        return s.nodes.values().stream().filter(n->s.locationIds.contains(n.getId())&&isServiceLevel(n.getLevel())).map(n->{List<Booking> b=byLocation.getOrDefault(n.getId(),List.of());long unserved=b.stream().filter(x->x.getProviderId()==null&&x.getStatus()==BookingStatus.PENDING).count();ServiceAreaCoverage c=cover.get(n.getId());return new RegionalOperatorOperationsView.CoverageRow(n.getId(),names.get(n.getId()),n.getLevel().name(),c==null?"NOT_CONFIGURED":c.getStatus().name(),providerCounts.getOrDefault(n.getId(),0L),b.size(),unserved);}).sorted(Comparator.comparingLong(RegionalOperatorOperationsView.CoverageRow::unservedRequests).reversed()).toList();
    }

    @Transactional
    public void requestCoverage(UUID actor, RegionalOperatorOperationsView.CoverageRequest request) {
        Scope s=scope(actor); LocationNode location=s.nodes.get(request.locationId());
        if(location==null||!s.locationIds.contains(location.getId()))throw new AccessDeniedException("Location is outside your assigned region.");
        if(request.reason()==null||request.reason().isBlank()||request.reason().trim().length()<12||request.reason().length()>1000)throw new IllegalArgumentException("Explain the coverage need in 12–1000 characters.");
        audits.save(new AdminAuditRecord(actor,"COVERAGE_EXPANSION_REQUESTED","SERVICE_COVERAGE_REQUEST",location.getId().toString(),null,request.reason().trim(),null));
    }

    @Transactional(readOnly=true)
    public RegionalOperatorOperationsView.DemandView demand(UUID actor) {
        Scope s=scope(actor);Map<UUID,String> serviceNames=serviceNames();Map<UUID,String> names=locationNames(s);
        Map<UUID,List<Booking>> byService=s.bookings.stream().collect(Collectors.groupingBy(Booking::getServiceId));
        List<RegionalOperatorOperationsView.ServiceDemand> serviceRows=byService.entrySet().stream().map(e->new RegionalOperatorOperationsView.ServiceDemand(serviceNames.getOrDefault(e.getKey(),"Service"),e.getValue().size(),e.getValue().stream().filter(b->b.getStatus()==BookingStatus.CANCELLED).count())).sorted(Comparator.comparingLong(RegionalOperatorOperationsView.ServiceDemand::requests).reversed()).limit(12).toList();
        Map<UUID,Long> providerCounts=availableProviderCounts(s);Map<UUID,List<Booking>> byLocation=s.bookings.stream().collect(Collectors.groupingBy(Booking::getLocationId));
        List<RegionalOperatorOperationsView.AreaDemand> areaRows=byLocation.entrySet().stream().map(e->{List<Booking> bs=e.getValue();long unserved=bs.stream().filter(b->b.getProviderId()==null&&b.getStatus()==BookingStatus.PENDING).count();return new RegionalOperatorOperationsView.AreaDemand(e.getKey(),names.getOrDefault(e.getKey(),"Assigned area"),bs.size(),providerCounts.getOrDefault(e.getKey(),0L),unserved,bs.stream().filter(b->b.getStatus()==BookingStatus.CANCELLED).count());}).sorted(Comparator.comparingLong(RegionalOperatorOperationsView.AreaDemand::requests).reversed()).limit(25).toList();
        return new RegionalOperatorOperationsView.DemandView(serviceRows,areaRows,s.bookings.stream().filter(b->b.getProviderId()==null&&b.getStatus()==BookingStatus.PENDING).count(),s.bookings.stream().filter(b->b.getStatus()==BookingStatus.CANCELLED).count());
    }

    @Transactional(readOnly=true)
    public List<RegionalOperatorOperationsView.ComplaintRow> complaints(UUID actor) {
        Scope s=scope(actor);Set<UUID> bookingIds=s.bookings.stream().map(Booking::getId).collect(Collectors.toSet());
        Map<UUID,String> bookingReferences=s.bookings.stream().collect(Collectors.toMap(Booking::getId,Booking::getBookingReference));
        return bookingIds.isEmpty()?List.of():disputes.findByBookingIdIn(bookingIds).stream().sorted(Comparator.comparing(DisputeCase::getCreatedAt).reversed()).map(d->{Instant end=d.getResolvedAt()==null?Instant.now():d.getResolvedAt();return new RegionalOperatorOperationsView.ComplaintRow(d.getId(),d.getCaseReference(),bookingReferences.getOrDefault(d.getBookingId(),"Booking"),d.getCategory(),d.getStatus().name(),d.getCreatedAt(),d.getResolvedAt(),d.getAssignedHandlerId(),Duration.between(d.getCreatedAt(),end).toHours());}).toList();
    }

    @Transactional
    public void assignComplaint(UUID actor,UUID id) { DisputeCase d=scopedDispute(actor,id); UUID prior=d.getAssignedHandlerId();d.assign(actor);disputes.save(d);audits.save(new AdminAuditRecord(actor,"REGIONAL_COMPLAINT_ASSIGNED","DISPUTE",id.toString(),prior==null?null:prior.toString(),actor.toString(),null)); }
    @Transactional
    public void escalateComplaint(UUID actor,UUID id,String reason) { DisputeCase d=scopedDispute(actor,id);if(reason==null||reason.isBlank()||reason.trim().length()<10||reason.length()>1000)throw new IllegalArgumentException("Add an escalation reason (10–1000 characters).");audits.save(new AdminAuditRecord(actor,"REGIONAL_COMPLAINT_ESCALATED","DISPUTE",id.toString(),d.getStatus().name(),reason.trim(),null)); }

    @Transactional(readOnly=true)
    public RegionalOperatorOperationsView.ReportsView reports(UUID actor) {
        Scope s=scope(actor);Map<UUID,String> names=locationNames(s);Map<UUID,Long> providerCounts=availableProviderCounts(s);
        Map<UUID,List<Booking>> byLoc=s.bookings.stream().collect(Collectors.groupingBy(Booking::getLocationId));
        List<RegionalOperatorOperationsView.ReportRow> rows=byLoc.entrySet().stream().map(e->{List<Booking> bs=e.getValue();long complete=bs.stream().filter(b->DONE.contains(b.getStatus())).count();LocationNode n=s.nodes.get(e.getKey());return new RegionalOperatorOperationsView.ReportRow(names.getOrDefault(e.getKey(),"Assigned area"),n==null?"AREA_LOCALITY":n.getLevel().name(),bs.size(),complete,bs.isEmpty()?0:Math.round(complete*10000.0/bs.size())/100.0,providerCounts.getOrDefault(e.getKey(),0L),bs.stream().filter(b->b.getStatus()==BookingStatus.CANCELLED).count());}).sorted(Comparator.comparingLong(RegionalOperatorOperationsView.ReportRow::bookings).reversed()).toList();
        long done=s.bookings.stream().filter(b->DONE.contains(b.getStatus())).count();Set<UUID> providerIds=s.allProviderAreas.stream().filter(a->s.locationIds.contains(a.getLocationId())).map(ProviderAreaAvailability::getProviderId).collect(Collectors.toSet());List<com.bashabondhu.review.domain.CustomerReview> rs=providerIds.isEmpty()?List.of():reviews.findByProviderIdInAndVisibility(providerIds,ReviewVisibility.PUBLISHED);
        double rating=rs.isEmpty()?0:Math.round(rs.stream().mapToInt(com.bashabondhu.review.domain.CustomerReview::getRating).average().orElse(0)*100.0)/100.0;
        Map<UUID,ServiceOffering> serviceById=services.findAll().stream().collect(Collectors.toMap(ServiceOffering::getId,x->x,(a,b)->a));Map<String,List<Booking>> byCategory=s.bookings.stream().collect(Collectors.groupingBy(b->{ServiceOffering offering=serviceById.get(b.getServiceId());return offering==null?"Other services":offering.getCategorySlug();}));List<RegionalOperatorOperationsView.ServiceDemand> serviceRows=byCategory.entrySet().stream().map(e->new RegionalOperatorOperationsView.ServiceDemand(prettyCategory(e.getKey()),e.getValue().size(),e.getValue().stream().filter(b->b.getStatus()==BookingStatus.CANCELLED).count())).sorted(Comparator.comparingLong(RegionalOperatorOperationsView.ServiceDemand::requests).reversed()).toList();
        return new RegionalOperatorOperationsView.ReportsView(rows,serviceRows,s.bookings.size(),done,s.bookings.stream().filter(b->b.getStatus()==BookingStatus.CANCELLED).count(),s.bookings.isEmpty()?0:Math.round(done*10000.0/s.bookings.size())/100.0,rating);
    }

    private DisputeCase scopedDispute(UUID actor,UUID id) { Scope s=scope(actor);DisputeCase d=disputes.findById(id).orElseThrow(()->new NoSuchElementException("Complaint was not found."));if(s.bookings.stream().noneMatch(b->b.getId().equals(d.getBookingId())))throw new AccessDeniedException("Complaint is outside your assigned region.");return d; }
    private Scope scope(UUID actor) {
        users.findById(actor).filter(u->u.getRole()==Role.REGIONAL_OPERATOR&&u.getStatus()==AccountStatus.ACTIVE).orElseThrow(()->new AccessDeniedException("An active Regional Operator account is required."));
        List<LocationNode> all=locations.findAllByOrderByLevelAscNameAsc();Map<UUID,LocationNode> nodes=all.stream().collect(Collectors.toMap(LocationNode::getId,n->n));List<ServiceAreaCoverage> cover=coverage.findAll();Set<UUID> roots=new HashSet<>();all.stream().filter(n->actor.equals(n.getRegionalOperatorId())).map(LocationNode::getId).forEach(roots::add);cover.stream().filter(c->actor.equals(c.getRegionalOperatorId())).map(ServiceAreaCoverage::getLocationId).forEach(roots::add);
        Set<UUID> locIds=all.stream().filter(n->inScope(n,roots,nodes)).map(LocationNode::getId).collect(Collectors.toSet());List<UUID> activeServiceIds=services.findAll().stream().filter(ServiceOffering::isActive).map(ServiceOffering::getId).toList();List<Booking> scoped=locIds.isEmpty()||activeServiceIds.isEmpty()?List.of():bookings.findByLocationIdInAndServiceIdIn(locIds,activeServiceIds);return new Scope(nodes,cover,locIds,scoped,providerAreas.findAll(),activeServiceIds.isEmpty()?List.of():capabilities.findByServiceIdInAndStatusAndEnabledTrue(activeServiceIds,ProviderCapabilityStatus.APPROVED));
    }
    private static boolean inScope(LocationNode n,Set<UUID> roots,Map<UUID,LocationNode> nodes){LocationNode cur=n;while(cur!=null){if(roots.contains(cur.getId()))return true;cur=cur.getParentId()==null?null:nodes.get(cur.getParentId());}return false;}
    private static boolean isServiceLevel(LocationLevel l){return l==LocationLevel.DISTRICT||l==LocationLevel.UPAZILA_THANA||l==LocationLevel.UNION_WARD||l==LocationLevel.AREA_LOCALITY;}
    private Set<UUID> descendantsAtLevel(UUID parent,LocationLevel wanted,Scope s){if(parent==null)return s.locationIds;LocationNode node=s.nodes.get(parent);if(node==null||!s.locationIds.contains(parent))throw new AccessDeniedException("Location is outside your assigned region.");Set<UUID> childIds=new HashSet<>();for(LocationNode n:s.nodes.values())if(s.locationIds.contains(n.getId())&&isDescendant(n,parent,s.nodes))childIds.add(n.getId());if(node.getLevel()==wanted)childIds.add(parent);return childIds;}
    private static boolean isDescendant(LocationNode n,UUID ancestor,Map<UUID,LocationNode> nodes){LocationNode c=n;while(c!=null){if(ancestor.equals(c.getParentId()))return true;c=c.getParentId()==null?null:nodes.get(c.getParentId());}return false;}
    private static boolean isDelayed(Booking b){return !DONE.contains(b.getStatus())&&b.getStatus()!=BookingStatus.CANCELLED&&b.getScheduledAt().isBefore(Instant.now().minus(Duration.ofHours(2)));}
    private Map<UUID,Long> availableProviderCounts(Scope s){Set<UUID> approved=s.providerCapabilities.stream().map(ProviderServiceCapability::getProviderId).collect(Collectors.toSet());Set<UUID> active=users.findAllById(approved).stream().filter(u->u.getRole()==Role.PROVIDER&&u.getStatus()==AccountStatus.ACTIVE).map(UserAccount::getId).collect(Collectors.toSet());return s.allProviderAreas.stream().filter(a->s.locationIds.contains(a.getLocationId())&&a.isAvailable()&&active.contains(a.getProviderId())).collect(Collectors.groupingBy(ProviderAreaAvailability::getLocationId,Collectors.mapping(ProviderAreaAvailability::getProviderId,Collectors.collectingAndThen(Collectors.toSet(),set->(long)set.size()))));}
    private static String locationPath(LocationNode node,Map<UUID,LocationNode> nodes){Deque<String> parts=new ArrayDeque<>();LocationNode current=node;while(current!=null){parts.addFirst(current.getName());current=current.getParentId()==null?null:nodes.get(current.getParentId());}return String.join(" → ",parts);}
    private static String prettyCategory(String slug){return Arrays.stream(slug.replace('-',' ').replace('_',' ').split("\\s+")).filter(part->!part.isBlank()).map(part->Character.toUpperCase(part.charAt(0))+part.substring(1)).collect(Collectors.joining(" "));}
    private Map<UUID,String> serviceNames(){return services.findAll().stream().collect(Collectors.toMap(ServiceOffering::getId,ServiceOffering::getName,(a,b)->a));}
    private static Map<UUID,String> locationNames(Scope s){return s.nodes.values().stream().filter(n->s.locationIds.contains(n.getId())).collect(Collectors.toMap(LocationNode::getId,LocationNode::getName));}
    private Map<UUID,String> userNames(Set<UUID> ids){return users.findAllById(ids).stream().collect(Collectors.toMap(UserAccount::getId,UserAccount::getFullName));}
    private record Scope(Map<UUID,LocationNode> nodes,List<ServiceAreaCoverage> coverage,Set<UUID> locationIds,List<Booking> bookings,List<ProviderAreaAvailability> allProviderAreas,List<ProviderServiceCapability> providerCapabilities){}
}
