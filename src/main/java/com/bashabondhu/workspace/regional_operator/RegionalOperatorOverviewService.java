package com.bashabondhu.workspace.regional_operator;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.dispute.domain.DisputeStatus;
import com.bashabondhu.dispute.persistence.DisputeCaseRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegionalOperatorOverviewService {
    private static final Set<BookingStatus> COMPLETED = Set.of(BookingStatus.COMPLETED, BookingStatus.CUSTOMER_CONFIRMED, BookingStatus.CLOSED);
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverage;
    private final ProviderAreaAvailabilityRepository providerAreas;
    private final ProviderServiceCapabilityRepository capabilities;
    private final ServiceOfferingRepository services;
    private final UserAccountRepository users;
    private final BookingRepository bookings;
    private final DisputeCaseRepository disputes;

    public RegionalOperatorOverviewService(LocationRepository locations, ServiceAreaCoverageRepository coverage,
            ProviderAreaAvailabilityRepository providerAreas, ProviderServiceCapabilityRepository capabilities,
            ServiceOfferingRepository services, UserAccountRepository users, BookingRepository bookings,
            DisputeCaseRepository disputes) {
        this.locations=locations; this.coverage=coverage; this.providerAreas=providerAreas; this.capabilities=capabilities;
        this.services=services; this.users=users; this.bookings=bookings; this.disputes=disputes;
    }

    @Transactional(readOnly=true)
    public RegionalOperatorOverviewView overview(UUID operatorId) {
        users.findById(operatorId).filter(user->user.getRole()==Role.REGIONAL_OPERATOR&&user.getStatus()==AccountStatus.ACTIVE)
                .orElseThrow(()->new AccessDeniedException("An active Regional Operator account is required."));
        List<LocationNode> all=locations.findAllByOrderByLevelAscNameAsc();
        Map<UUID,LocationNode> byId=all.stream().collect(Collectors.toMap(LocationNode::getId,node->node));
        Set<UUID> assignedRoots=new HashSet<>();
        all.stream().filter(node->operatorId.equals(node.getRegionalOperatorId())).map(LocationNode::getId).forEach(assignedRoots::add);
        coverage.findAll().stream().filter(row->operatorId.equals(row.getRegionalOperatorId())).map(ServiceAreaCoverage::getLocationId).forEach(assignedRoots::add);
        Set<UUID> scope=all.stream().filter(node->isInScope(node,assignedRoots,byId)).map(LocationNode::getId).collect(Collectors.toSet());

        List<String> divisions=all.stream().filter(node->scope.contains(node.getId())&&node.getLevel()==LocationLevel.DIVISION)
                .map(LocationNode::getName).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        List<String> districts=all.stream().filter(node->scope.contains(node.getId())&&node.getLevel()==LocationLevel.DISTRICT)
                .map(LocationNode::getName).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        List<LocationNode> serviceLocations=all.stream().filter(node->scope.contains(node.getId())&&isServiceLocation(node.getLevel())).toList();
        Set<UUID> serviceLocationIds=serviceLocations.stream().map(LocationNode::getId).collect(Collectors.toSet());
        List<ServiceAreaCoverage> scopedCoverage=coverage.findAll().stream().filter(row->serviceLocationIds.contains(row.getLocationId())).toList();
        long activeAreas=scopedCoverage.stream().filter(row->row.getStatus()==ServiceCoverageStatus.ACTIVE).map(ServiceAreaCoverage::getLocationId).distinct().count();
        double coveragePercent=serviceLocationIds.isEmpty()?0:Math.round(activeAreas*10000.0/serviceLocationIds.size())/100.0;

        Set<UUID> serviceIds=services.findAll().stream().filter(ServiceOffering::isActive).map(ServiceOffering::getId).collect(Collectors.toSet());
        Set<UUID> approvedProviders=serviceIds.isEmpty()?Set.of():capabilities.findByServiceIdInAndStatusAndEnabledTrue(
                        serviceIds.stream().toList(),ProviderCapabilityStatus.APPROVED).stream()
                .map(com.bashabondhu.provider.domain.ProviderServiceCapability::getProviderId).collect(Collectors.toSet());
        Set<UUID> activeAccounts=users.findAllById(approvedProviders).stream().filter(user->user.getRole()==Role.PROVIDER&&user.getStatus()==AccountStatus.ACTIVE)
                .map(com.bashabondhu.auth.domain.UserAccount::getId).collect(Collectors.toSet());
        long availableProviders=providerAreas.findByLocationIdInAndAvailableTrue(serviceLocationIds).stream()
                .map(ProviderAreaAvailability::getProviderId).filter(activeAccounts::contains).distinct().count();

        List<Booking> scopedBookings=scope.isEmpty()||serviceIds.isEmpty()?List.of():bookings.findByLocationIdInAndServiceIdIn(scope,serviceIds);
        long pending=scopedBookings.stream().filter(row->row.getStatus()==BookingStatus.PENDING).count();
        long completed=scopedBookings.stream().filter(row->COMPLETED.contains(row.getStatus())).count();
        Set<UUID> bookingIds=scopedBookings.stream().map(Booking::getId).collect(Collectors.toSet());
        long openComplaints=bookingIds.isEmpty()?0:disputes.findByBookingIdIn(bookingIds).stream()
                .filter(row->row.getStatus()!=DisputeStatus.RESOLVED&&row.getStatus()!=DisputeStatus.CLOSED).count();
        return new RegionalOperatorOverviewView(divisions,districts,activeAreas,availableProviders,pending,completed,openComplaints,coveragePercent,serviceLocationIds.size());
    }

    private static boolean isInScope(LocationNode node,Set<UUID> assignedRoots,Map<UUID,LocationNode> byId) {
        LocationNode cursor=node;
        while(cursor!=null){if(assignedRoots.contains(cursor.getId()))return true;cursor=cursor.getParentId()==null?null:byId.get(cursor.getParentId());}
        return false;
    }
    private static boolean isServiceLocation(LocationLevel level){return level==LocationLevel.DISTRICT||level==LocationLevel.UPAZILA_THANA||level==LocationLevel.UNION_WARD||level==LocationLevel.AREA_LOCALITY;}
}
