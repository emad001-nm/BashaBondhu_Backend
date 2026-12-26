package com.bashabondhu.workspace.service_manager;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.domain.ManagerPermission;
import com.bashabondhu.admin.domain.ManagerProfile;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.admin.persistence.ManagerProfileRepository;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.api.AdditionalChargeRequest;
import com.bashabondhu.catalog.api.PricingVersionView;
import com.bashabondhu.catalog.api.RegionalAdjustmentRequest;
import com.bashabondhu.catalog.api.ServicePricingRequest;
import com.bashabondhu.catalog.application.PricingManagementService;
import com.bashabondhu.catalog.domain.PricingRegionalAdjustment;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.domain.ServicePricingVersion;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.provider.domain.ProviderPublicProfile;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.persistence.ProviderPublicProfileRepository;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import com.bashabondhu.quotation.domain.Quotation;
import com.bashabondhu.quotation.domain.QuotationStatus;
import com.bashabondhu.quotation.persistence.QuotationRepository;
import com.bashabondhu.quotation.persistence.QuotationPolicyRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.bashabondhu.workspace.service_manager.ServiceManagerInsightsViews.*;

@Service
public class ServiceManagerInsightsService {
    private static final ZoneId BD = ZoneId.of("Asia/Dhaka");
    private static final Set<BookingStatus> LIVE = Set.of(BookingStatus.PENDING, BookingStatus.CONFIRMED,
            BookingStatus.PROVIDER_ASSIGNED, BookingStatus.PROVIDER_ON_THE_WAY, BookingStatus.ARRIVED,
            BookingStatus.IN_PROGRESS, BookingStatus.ACTIVE);
    private final ManagerProfileRepository profiles;
    private final ServiceCategoryRepository categories;
    private final ServiceOfferingRepository services;
    private final ServicePricingVersionRepository pricingVersions;
    private final PricingManagementService pricing;
    private final QuotationRepository quotations;
    private final QuotationPolicyRepository quotationPolicies;
    private final BookingRepository bookings;
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverage;
    private final ProviderAreaAvailabilityRepository providerAreas;
    private final ProviderPublicProfileRepository providerProfiles;
    private final ProviderServiceCapabilityRepository capabilities;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;

    public ServiceManagerInsightsService(ManagerProfileRepository profiles, ServiceCategoryRepository categories,
            ServiceOfferingRepository services, ServicePricingVersionRepository pricingVersions,
            PricingManagementService pricing, QuotationRepository quotations, QuotationPolicyRepository quotationPolicies, BookingRepository bookings,
            LocationRepository locations, ServiceAreaCoverageRepository coverage,
            ProviderAreaAvailabilityRepository providerAreas, ProviderPublicProfileRepository providerProfiles,
            ProviderServiceCapabilityRepository capabilities, UserAccountRepository users, AdminAuditRepository audits) {
        this.profiles=profiles; this.categories=categories; this.services=services; this.pricingVersions=pricingVersions;
        this.pricing=pricing; this.quotations=quotations; this.quotationPolicies=quotationPolicies; this.bookings=bookings; this.locations=locations;
        this.coverage=coverage; this.providerAreas=providerAreas; this.providerProfiles=providerProfiles; this.capabilities=capabilities;
        this.users=users; this.audits=audits;
    }

    @Transactional(readOnly=true)
    public List<PriceRow> priceHistory(UUID managerId) {
        Scope s=scope(managerId,ManagerPermission.PRICING_VIEW);
        List<ServicePricingVersion> versions=pricingVersions.findAllByServiceIdInOrderByEffectiveFromDesc(s.serviceIds());
        Map<UUID,ServiceOffering> serviceMap=services.findAllById(s.serviceIds()).stream().collect(Collectors.toMap(ServiceOffering::getId,x->x));
        Set<UUID> locIds=versions.stream().flatMap(v->v.getRegionalAdjustments().stream()).map(PricingRegionalAdjustment::getLocationId).collect(Collectors.toSet());
        Map<UUID,String> names=locations.findAllById(locIds).stream().collect(Collectors.toMap(LocationNode::getId,LocationNode::getName));
        return versions.stream().map(v->{var service=serviceMap.get(v.getServiceId()); if(service==null)return null;
            String actor=users.findById(v.getCreatedBy()).map(com.bashabondhu.auth.domain.UserAccount::getFullName).orElse("Former account");
            return new PriceRow(v.getServiceId(),service.getName(),service.getCategorySlug(),v.getEffectiveFrom(),v.getDefaultPrice(),v.getMinimumPrice(),v.getStartingPrice(),v.getInspectionFee(),v.getCreatedBy(),actor,v.getReason(),
                v.getRegionalAdjustments().stream().map(a->new RegionalPrice(a.getLocationId(),names.get(a.getLocationId()),a.getMode(),a.getValue(),a.getNote())).toList());})
                .filter(Objects::nonNull).toList();
    }

    @Transactional(readOnly=true)
    public PriceOptions priceOptions(UUID managerId) {
        Scope s=scope(managerId,ManagerPermission.PRICING_VIEW);
        Map<UUID,LocationNode> locs=locations.findAllById(s.locations()).stream().filter(x->x.getLevel()!=LocationLevel.COUNTRY&&x.getLevel()!=LocationLevel.DIVISION).collect(Collectors.toMap(LocationNode::getId,x->x));
        List<AreaOption> areas=locs.values().stream().map(x->new AreaOption(x.getId(),x.getName(),x.getParentId()==null?null:Optional.ofNullable(locs.get(x.getParentId())).map(LocationNode::getName).orElse(null))).sorted(Comparator.comparing(AreaOption::name,String.CASE_INSENSITIVE_ORDER)).toList();
        List<ServiceOption> options=services.findAllById(s.serviceIds()).stream().map(x->new ServiceOption(x.getId(),x.getName(),x.getCategorySlug())).sorted(Comparator.comparing(ServiceOption::name,String.CASE_INSENSITIVE_ORDER)).toList();
        return new PriceOptions(options,areas);
    }

    @Transactional
    public void suggestRegionalPrice(UUID managerId, RegionalPriceRequest request, String remote) {
        Scope s=scope(managerId,ManagerPermission.PRICING_SUGGEST);
        requireServiceLocation(s,request.serviceId(),request.locationId());
        validateRegional(request);
        audits.save(new AdminAuditRecord(managerId,"MANAGER_REGIONAL_PRICE_SUGGESTED","SERVICE",request.serviceId().toString(),null,
                "location="+request.locationId()+"; mode="+request.mode()+"; value="+request.value()+"; effectiveFrom="+request.effectiveFrom()+"; reason="+request.reason().trim(),remote));
    }

    @Transactional
    public PriceRow applyRegionalPrice(UUID managerId, RegionalPriceRequest request, String remote) {
        Scope s=scope(managerId,ManagerPermission.PRICING_ADJUST);
        ServiceOffering service=requireServiceLocation(s,request.serviceId(),request.locationId()); validateRegional(request);
        List<ServicePricingVersion> existing=pricingVersions.findAllByServiceIdInOrderByEffectiveFromDesc(List.of(service.getId()));
        ServicePricingVersion previous=existing.stream().filter(v->!v.getEffectiveFrom().isAfter(request.effectiveFrom())).findFirst()
                .orElseThrow(()->new IllegalArgumentException("Create a base service price before applying a regional adjustment."));
        Map<UUID,RegionalAdjustmentRequest> adjustments=new LinkedHashMap<>();
        previous.getRegionalAdjustments().forEach(a->adjustments.put(a.getLocationId(),new RegionalAdjustmentRequest(a.getLocationId(),a.getMode(),a.getValue(),a.getNote())));
        BigDecimal oldValue=regionalPrice(previous,request.locationId());
        adjustments.put(request.locationId(),new RegionalAdjustmentRequest(request.locationId(),request.mode(),request.value(),request.reason().trim()));
        var charges=previous.getAdditionalCharges().stream().map(c->new AdditionalChargeRequest(c.getName(),c.getAmount())).toList();
        ServicePricingRequest versionRequest=new ServicePricingRequest(request.effectiveFrom(),previous.getDefaultPrice(),previous.getMinimumPrice(),
                previous.getStartingPrice(),previous.getInspectionFee(),charges,List.copyOf(adjustments.values()),request.reason().trim());
        PricingVersionView saved=pricing.createVersion(managerId,service.getId(),versionRequest,remote);
        BigDecimal nextValue=regionalPrice(saved,request.locationId());
        audits.save(new AdminAuditRecord(managerId,"MANAGER_REGIONAL_PRICE_ADJUSTED","SERVICE",service.getId().toString(),
                "location="+request.locationId()+"; price="+oldValue,"location="+request.locationId()+"; price="+nextValue+"; effectiveFrom="+request.effectiveFrom()+"; reason="+request.reason().trim(),remote));
        String locationName=locations.findById(request.locationId()).map(LocationNode::getName).orElse(null);
        return new PriceRow(service.getId(),service.getName(),service.getCategorySlug(),saved.effectiveFrom(),saved.defaultPrice(),saved.minimumPrice(),saved.startingPrice(),saved.inspectionFee(),managerId,users.findById(managerId).map(com.bashabondhu.auth.domain.UserAccount::getFullName).orElse("Manager"),saved.reason(),
                saved.regionalAdjustments().stream().map(a->new RegionalPrice(a.locationId(),a.locationName()==null?locationName:a.locationName(),a.mode(),a.value(),a.note())).toList());
    }

    @Transactional(readOnly=true)
    public Page<QuotationRow> quotationMonitoring(UUID managerId,String query,Boolean unusual,Boolean delayed,Pageable page) {
        Scope s=scope(managerId,ManagerPermission.QUOTATIONS_MONITOR); String term=query==null?"":query.trim().toLowerCase(Locale.ROOT);
        if(s.locations().isEmpty()||s.serviceIds().isEmpty())return Page.empty(page);
        List<Quotation> scopedQuotes=quotations.findAll((root,cq,cb)->cb.and(root.get("locationId").in(s.locations()),root.get("serviceId").in(s.serviceIds())));
        List<QuotationRow> rows=scopedQuotes.stream().map(q->quotationRow(q,s)).filter(Objects::nonNull)
                .filter(q->term.isBlank()||q.reference().toLowerCase(Locale.ROOT).contains(term)||(q.bookingReference()!=null&&q.bookingReference().toLowerCase(Locale.ROOT).contains(term))||q.providerName().toLowerCase(Locale.ROOT).contains(term)||q.customerName().toLowerCase(Locale.ROOT).contains(term))
                .filter(q->unusual==null||q.unusualPrice()==unusual).filter(q->delayed==null||q.delayed()==delayed)
                .sorted(Comparator.comparing(QuotationRow::submittedAt,Comparator.nullsLast(Comparator.reverseOrder()))).toList();
        return page(rows,page);
    }

    @Transactional
    public void escalateQuotation(UUID managerId,UUID id,String reason,String remote) {
        Scope s=scope(managerId,ManagerPermission.QUOTATION_ESCALATE);
        Quotation q=quotations.findById(id).orElseThrow(()->new IllegalArgumentException("Quotation not found in your assignment."));
        if(quotationRow(q,s)==null)throw new IllegalArgumentException("Quotation not found in your assignment.");
        audits.save(new AdminAuditRecord(managerId,"MANAGER_QUOTATION_ESCALATED","QUOTATION",q.getReference(),null,reason.trim(),remote));
    }

    @Transactional(readOnly=true)
    public List<ServiceAreaRow> serviceAreas(UUID managerId) {
        Scope s=scope(managerId,ManagerPermission.SERVICE_AREAS_VIEW);
        Map<UUID,ServiceAreaCoverage> coverageByLocation=coverage.findAll().stream().filter(c->s.locations().contains(c.getLocationId())).collect(Collectors.toMap(ServiceAreaCoverage::getLocationId,c->c,(a,b)->a));
        Set<UUID> approvedProviders=capabilities.findByServiceIdInAndStatusAndEnabledTrue(s.serviceIds().stream().toList(),ProviderCapabilityStatus.APPROVED).stream().map(com.bashabondhu.provider.domain.ProviderServiceCapability::getProviderId).collect(Collectors.toSet());
        Set<UUID> activeProviders=users.findAllById(approvedProviders).stream().filter(u->u.getRole()==Role.PROVIDER&&u.getStatus()==AccountStatus.ACTIVE).map(com.bashabondhu.auth.domain.UserAccount::getId).collect(Collectors.toSet());
        Map<UUID,Set<UUID>> providersByLocation=providerAreas.findByLocationIdInAndAvailableTrue(s.locations()).stream().filter(a->activeProviders.contains(a.getProviderId())).collect(Collectors.groupingBy(ProviderAreaAvailability::getLocationId,Collectors.mapping(ProviderAreaAvailability::getProviderId,Collectors.toSet())));
        Map<UUID,Long> demand=bookings.findByLocationIdInAndServiceIdIn(s.locations(),s.serviceIds()).stream().collect(Collectors.groupingBy(Booking::getLocationId,Collectors.counting()));
        Map<UUID,LocationNode> locationMap=locations.findAllById(s.locations()).stream().collect(Collectors.toMap(LocationNode::getId,x->x));
        return locationMap.values().stream().filter(x->x.getLevel()!=LocationLevel.COUNTRY&&x.getLevel()!=LocationLevel.DIVISION)
                .map(location->{ServiceAreaCoverage c=coverageByLocation.get(location.getId()); long providerCount=providersByLocation.getOrDefault(location.getId(),Set.of()).size();
                    String status=c==null?"NOT_CONFIGURED":c.getStatus().name(); LocationNode parent=location.getParentId()==null?null:locationMap.get(location.getParentId());
                    return new ServiceAreaRow(location.getId(),location.getName(),parent==null?null:parent.getName(),status,providerCount,demand.getOrDefault(location.getId(),0L),providerCount==0);})
                .sorted(Comparator.comparing(ServiceAreaRow::locationName,String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @Transactional
    public void recommendExpansion(UUID managerId,UUID locationId,String reason,String remote) {
        Scope s=scope(managerId,ManagerPermission.SERVICE_AREA_EXPANSION_RECOMMEND);
        if(!s.locations().contains(locationId))throw new IllegalArgumentException("Location is outside your assigned region.");
        LocationNode location=locations.findById(locationId).orElseThrow();
        audits.save(new AdminAuditRecord(managerId,"MANAGER_SERVICE_AREA_EXPANSION_RECOMMENDED","LOCATION",locationId.toString(),null,location.getName()+"; reason="+reason.trim(),remote));
    }

    @Transactional(readOnly=true)
    public List<ProviderSchedule> schedules(UUID managerId) {
        Scope s=scope(managerId,ManagerPermission.SCHEDULE_VIEW);
        if(s.locations().isEmpty()||s.serviceIds().isEmpty())return List.of();
        Set<UUID> capable=capabilities.findByServiceIdInAndStatusAndEnabledTrue(s.serviceIds().stream().toList(),ProviderCapabilityStatus.APPROVED).stream().map(com.bashabondhu.provider.domain.ProviderServiceCapability::getProviderId).collect(Collectors.toSet());
        Set<UUID> providerIds=providerAreas.findAll().stream().filter(a->s.locations().contains(a.getLocationId())&&capable.contains(a.getProviderId())).map(ProviderAreaAvailability::getProviderId).collect(Collectors.toSet());
        List<Booking> rows=bookings.findByLocationIdInAndServiceIdIn(s.locations(),s.serviceIds()).stream().filter(b->b.getProviderId()!=null&&providerIds.contains(b.getProviderId())).toList();
        Map<UUID,List<Booking>> byProvider=rows.stream().collect(Collectors.groupingBy(Booking::getProviderId));
        return providerProfiles.findAllById(providerIds).stream().map(profile->{var user=users.findById(profile.getProviderId()).orElse(null); if(user==null||user.getRole()!=Role.PROVIDER||user.getStatus()!=AccountStatus.ACTIVE)return null;
            List<Booking> own=byProvider.getOrDefault(profile.getProviderId(),List.of()).stream().filter(b->LIVE.contains(b.getStatus())).toList();
            long conflicts=0; for(int i=0;i<own.size();i++)for(int j=i+1;j<own.size();j++){Instant a=own.get(i).getScheduledAt(),b=own.get(j).getScheduledAt();if(Math.abs(a.getEpochSecond()-b.getEpochSecond())<3600)conflicts++;}
            long overdue=own.stream().filter(b->b.getScheduledAt().isBefore(Instant.now())&&Set.of(BookingStatus.PENDING,BookingStatus.CONFIRMED,BookingStatus.PROVIDER_ASSIGNED).contains(b.getStatus())).count();
            return new ProviderSchedule(profile.getProviderId(),user.getFullName(),profile.isBookingAvailable(),profile.getWorkingSchedule().stream().map(slot->new ScheduleSlot(slot.getDayOfWeek(),slot.getStartTime(),slot.getEndTime(),slot.getBreakStart(),slot.getBreakEnd(),slot.isActive())).toList(),profile.getBlockedDates().stream().map(ProviderPublicProfile.BlockedDate::getDate).toList(),own.size(),conflicts,overdue);})
                .filter(Objects::nonNull).sorted(Comparator.comparing(ProviderSchedule::providerName,String.CASE_INSENSITIVE_ORDER)).toList();
    }

    @Transactional
    public void escalateMissedAppointments(UUID managerId,UUID providerId,String reason,String remote) {
        Scope s=scope(managerId,ManagerPermission.MISSED_APPOINTMENT_ESCALATE);
        boolean inScope=s.locations().stream().anyMatch(location->providerAreas.findByLocationIdInAndAvailableTrue(List.of(location)).stream().anyMatch(a->a.getProviderId().equals(providerId)));
        if(!inScope)throw new IllegalArgumentException("Provider is outside your assigned service areas.");
        audits.save(new AdminAuditRecord(managerId,"MANAGER_MISSED_APPOINTMENTS_ESCALATED","PROVIDER",providerId.toString(),null,reason.trim(),remote));
    }

    private QuotationRow quotationRow(Quotation q,Scope s) {
        Booking booking=q.getBookingId()==null?null:bookings.findById(q.getBookingId()).orElse(null);
        UUID locationId=q.getLocationId()!=null?q.getLocationId():booking==null?null:booking.getLocationId();
        UUID serviceId=q.getServiceId()!=null?q.getServiceId():booking==null?null:booking.getServiceId();
        if(locationId==null||serviceId==null||!s.locations().contains(locationId)||!s.serviceIds().contains(serviceId))return null;
        var provider=users.findById(q.getProviderId()).orElse(null);var customer=users.findById(q.getCustomerId()).orElse(null);
        ServicePricingVersion baseline=pricingVersions.findTopByServiceIdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(q.getServiceId(),LocalDate.now()).orElse(null);
        int threshold=quotationPolicies.findById(1).map(com.bashabondhu.quotation.domain.QuotationPolicy::getSuspiciousDeviationPercent).orElse(100);
        boolean unusual=baseline!=null&&baseline.getDefaultPrice().signum()>0&&q.getAmount().subtract(baseline.getDefaultPrice()).abs().multiply(BigDecimal.valueOf(100)).divide(baseline.getDefaultPrice(),RoundingMode.HALF_UP).compareTo(BigDecimal.valueOf(threshold))>0;
        Instant submitted=q.getSubmittedAt()==null?q.getCreatedAt():q.getSubmittedAt();
        boolean delayed=(q.getStatus()==QuotationStatus.SUBMITTED||q.getStatus()==QuotationStatus.SENT)&&submitted!=null&&submitted.plusSeconds(86400).isBefore(Instant.now());
        return new QuotationRow(q.getId(),q.getReference(),booking==null?null:booking.getBookingReference(),q.getProviderId(),provider==null?"Provider":provider.getFullName(),customer==null?"Customer":customer.getFullName(),q.getAmount(),q.getStatus(),submitted,delayed,unusual,q.getComplaintSummary()!=null||q.getStatus()==QuotationStatus.DISPUTED);
    }
    private ServiceOffering requireServiceLocation(Scope s,UUID serviceId,UUID locationId){if(!s.serviceIds().contains(serviceId)||!s.locations().contains(locationId))throw new IllegalArgumentException("Service or location is outside your assigned scope.");return services.findById(serviceId).orElseThrow();}
    private void validateRegional(RegionalPriceRequest r){if(r.serviceId()==null||r.locationId()==null||r.mode()==null||r.value()==null||r.effectiveFrom()==null||r.reason()==null||r.reason().isBlank())throw new IllegalArgumentException("All regional pricing fields are required.");if(r.effectiveFrom().isBefore(LocalDate.now(BD)))throw new IllegalArgumentException("Effective date cannot be in the past.");if(r.mode()==com.bashabondhu.catalog.domain.PricingAdjustmentMode.PERCENTAGE&&r.value().abs().compareTo(BigDecimal.valueOf(100))>0)throw new IllegalArgumentException("Percentage adjustment must be between -100 and 100.");if(r.mode()==com.bashabondhu.catalog.domain.PricingAdjustmentMode.FIXED_AMOUNT&&r.value().compareTo(BigDecimal.ZERO)<0)throw new IllegalArgumentException("Fixed regional price adjustment cannot be negative.");}
    private BigDecimal regionalPrice(ServicePricingVersion v,UUID location){return v.getRegionalAdjustments().stream().filter(a->a.getLocationId().equals(location)).findFirst().map(a->a.getMode()==com.bashabondhu.catalog.domain.PricingAdjustmentMode.PERCENTAGE?v.getDefaultPrice().multiply(BigDecimal.ONE.add(a.getValue().divide(BigDecimal.valueOf(100),4,RoundingMode.HALF_UP))).setScale(2,RoundingMode.HALF_UP):v.getDefaultPrice().add(a.getValue())).orElse(v.getDefaultPrice());}
    private BigDecimal regionalPrice(PricingVersionView v,UUID location){return v.regionalAdjustments().stream().filter(a->a.locationId().equals(location)).findFirst().map(a->a.mode()==com.bashabondhu.catalog.domain.PricingAdjustmentMode.PERCENTAGE?v.defaultPrice().multiply(BigDecimal.ONE.add(a.value().divide(BigDecimal.valueOf(100),4,RoundingMode.HALF_UP))).setScale(2,RoundingMode.HALF_UP):v.defaultPrice().add(a.value())).orElse(v.defaultPrice());}
    private <T> Page<T> page(List<T> rows,Pageable p){int start=(int)Math.min(p.getOffset(),rows.size()),end=Math.min(start+p.getPageSize(),rows.size());return new PageImpl<>(rows.subList(start,end),p,rows.size());}
    private Scope scope(UUID manager,ManagerPermission permission){ManagerProfile profile=profiles.findById(manager).orElseThrow(()->new AccessDeniedException("Manager assignment is missing."));if(!profile.getPermissions().contains(permission))throw new AccessDeniedException("This manager action is not assigned to your account.");List<ServiceCategory> allCats=categories.findAll();Map<UUID,ServiceCategory> byId=allCats.stream().collect(Collectors.toMap(ServiceCategory::getId,x->x));Set<String> assigned=profile.getCategorySlugs().stream().map(x->x.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());Set<String> catSlugs=allCats.stream().filter(c->assigned.contains(c.getSlug().toLowerCase(Locale.ROOT))||(c.getParentId()!=null&&Optional.ofNullable(byId.get(c.getParentId())).map(p->assigned.contains(p.getSlug().toLowerCase(Locale.ROOT))).orElse(false))).map(c->c.getSlug().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());Set<UUID> serviceIds=services.findAll().stream().filter(x->catSlugs.contains(x.getCategorySlug().toLowerCase(Locale.ROOT))).map(ServiceOffering::getId).collect(Collectors.toSet());List<LocationNode> allLoc=locations.findAll();Map<UUID,LocationNode> byLoc=allLoc.stream().collect(Collectors.toMap(LocationNode::getId,x->x));Set<UUID> divisions=allLoc.stream().filter(x->x.getLevel()==LocationLevel.DIVISION&&profile.getRegions().stream().anyMatch(code->code.equalsIgnoreCase(x.getCode()))).map(LocationNode::getId).collect(Collectors.toSet());Set<UUID> scoped=allLoc.stream().filter(x->{LocationNode c=x;while(c!=null){if(divisions.contains(c.getId()))return true;c=c.getParentId()==null?null:byLoc.get(c.getParentId());}return false;}).map(LocationNode::getId).collect(Collectors.toSet());return new Scope(catSlugs,serviceIds,scoped);}
    private record Scope(Set<String> categories,Set<UUID> serviceIds,Set<UUID> locations){}
}
