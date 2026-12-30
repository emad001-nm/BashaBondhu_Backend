package com.bashabondhu.admin.application;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.admin.domain.ManagerProfile;
import com.bashabondhu.admin.domain.ManagerPermission;
import com.bashabondhu.admin.persistence.ManagerProfileRepository;
import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.access.domain.AccessPermission;
import com.bashabondhu.access.domain.AccessRole;
import com.bashabondhu.access.domain.UserAccessRole;
import com.bashabondhu.access.persistence.AccessRoleRepository;
import com.bashabondhu.access.persistence.UserAccessRoleRepository;
import com.bashabondhu.booking.domain.AddressLabel;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingMethod;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.domain.ServicePricingVersion;
import com.bashabondhu.catalog.domain.PricingAdditionalCharge;
import com.bashabondhu.catalog.domain.PricingRegionalAdjustment;
import com.bashabondhu.catalog.domain.PricingAdjustmentMode;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.catalog.persistence.ServicePricingVersionRepository;
import com.bashabondhu.commission.domain.CommissionLedgerEntry;
import com.bashabondhu.commission.domain.CommissionRule;
import com.bashabondhu.commission.domain.CommissionScope;
import com.bashabondhu.commission.persistence.CommissionRuleRepository;
import com.bashabondhu.commission.persistence.CommissionLedgerRepository;
import com.bashabondhu.commission.persistence.CommissionRuleRepository;
import com.bashabondhu.dispute.domain.DisputeCase;
import com.bashabondhu.dispute.domain.DisputeHistory;
import com.bashabondhu.dispute.domain.DisputeDecision;
import com.bashabondhu.dispute.domain.DisputeKind;
import com.bashabondhu.dispute.domain.DisputeStatus;
import com.bashabondhu.dispute.persistence.DisputeCaseRepository;
import com.bashabondhu.dispute.persistence.DisputeHistoryRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.payment.domain.PaymentStatus;
import com.bashabondhu.payment.domain.PaymentCallbackReceipt;
import com.bashabondhu.payment.domain.PaymentReconciliation;
import com.bashabondhu.payment.domain.PaymentStatusHistory;
import com.bashabondhu.payment.domain.PaymentTransaction;
import com.bashabondhu.payment.persistence.PaymentCallbackReceiptRepository;
import com.bashabondhu.payment.persistence.PaymentReconciliationRepository;
import com.bashabondhu.payment.persistence.PaymentStatusHistoryRepository;
import com.bashabondhu.payment.persistence.PaymentTransactionRepository;
import com.bashabondhu.payout.domain.PayoutInformationStatus;
import com.bashabondhu.payout.domain.PayoutRequest;
import com.bashabondhu.payout.domain.PayoutHistory;
import com.bashabondhu.payout.domain.PayoutStatus;
import com.bashabondhu.payout.persistence.PayoutRepository;
import com.bashabondhu.payout.persistence.PayoutHistoryRepository;
import com.bashabondhu.promotion.domain.DiscountType;
import com.bashabondhu.promotion.domain.Promotion;
import com.bashabondhu.promotion.persistence.PromotionRepository;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.domain.ProviderPublicProfile;
import com.bashabondhu.provider.domain.ProviderServiceCapability;
import com.bashabondhu.provider.persistence.ProviderPublicProfileRepository;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import com.bashabondhu.warranty.domain.WarrantyPolicy;
import com.bashabondhu.warranty.persistence.WarrantyPolicyRepository;
import org.springframework.core.io.ClassPathResource;
import com.bashabondhu.refund.domain.RefundRequest;
import com.bashabondhu.refund.domain.RefundHistory;
import com.bashabondhu.refund.domain.RefundStatus;
import com.bashabondhu.refund.persistence.RefundRequestRepository;
import com.bashabondhu.refund.persistence.RefundHistoryRepository;
import com.bashabondhu.review.domain.CustomerReview;
import com.bashabondhu.review.domain.ReviewReport;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import com.bashabondhu.review.persistence.ReviewReportRepository;
import com.bashabondhu.servicearea.domain.ProviderAreaAvailability;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import com.bashabondhu.quotation.domain.Quotation;
import com.bashabondhu.quotation.domain.QuotationPolicy;
import com.bashabondhu.quotation.domain.QuotationStatus;
import com.bashabondhu.quotation.domain.QuotationStatusHistory;
import com.bashabondhu.quotation.persistence.QuotationPolicyRepository;
import com.bashabondhu.quotation.persistence.QuotationRepository;
import com.bashabondhu.quotation.persistence.QuotationStatusHistoryRepository;
import com.bashabondhu.support.domain.SupportCategory;
import com.bashabondhu.support.domain.SupportPriority;
import com.bashabondhu.support.domain.SupportTicket;
import com.bashabondhu.support.domain.SupportTicketHistory;
import com.bashabondhu.support.domain.SupportTicketStatus;
import com.bashabondhu.support.persistence.SupportCategoryRepository;
import com.bashabondhu.support.persistence.SupportPriorityRepository;
import com.bashabondhu.support.persistence.SupportTicketRepository;
import com.bashabondhu.support.persistence.SupportTicketHistoryRepository;
import com.bashabondhu.notification.domain.NotificationChannel;
import com.bashabondhu.notification.domain.NotificationDelivery;
import com.bashabondhu.notification.domain.NotificationDeliveryStatus;
import com.bashabondhu.notification.domain.NotificationEvent;
import com.bashabondhu.notification.domain.NotificationRule;
import com.bashabondhu.notification.domain.NotificationTemplate;
import com.bashabondhu.notification.domain.PlatformAnnouncement;
import com.bashabondhu.notification.persistence.NotificationDeliveryRepository;
import com.bashabondhu.notification.persistence.NotificationRuleRepository;
import com.bashabondhu.notification.persistence.NotificationTemplateRepository;
import com.bashabondhu.notification.persistence.PlatformAnnouncementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.core.annotation.Order;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Populates realistic Bangladesh demo data into MongoDB so Admin Overview
 * statistics, charts, and public discovery pages display real database-backed
 * records out of the box in local/demo environments.
 *
 * Strictly guarded by {@code app.demo-seed.enabled=true} and completely
 * idempotent (never duplicates rows or overwrites existing records).
 */
@Component
@Order(30)
@ConditionalOnProperty(prefix = "app.demo-seed", name = "enabled", havingValue = "true")
public class AdminDemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminDemoDataSeeder.class);
    private static final BigDecimal COMMISSION_RATE = new BigDecimal("15.00");

    private final MongoTemplate mongo;
    private final PasswordEncoder passwordEncoder;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final ManagerProfileRepository managerProfiles;
    private final AccessRoleRepository accessRoles;
    private final UserAccessRoleRepository userAccessRoles;
    private final LocationRepository locations;
    private final ServiceOfferingRepository services;
    private final ServicePricingVersionRepository pricingVersions;
    private final ProviderPublicProfileRepository profiles;
    private final ProviderServiceCapabilityRepository capabilities;
    private final ProviderAreaAvailabilityRepository areaAvailability;
    private final ServiceAreaCoverageRepository serviceAreaCoverages;
    private final QuotationRepository quotations;
    private final QuotationPolicyRepository quotationPolicies;
    private final QuotationStatusHistoryRepository quotationHistory;
    private final CommissionRuleRepository commissionRules;
    private final CommissionLedgerRepository commissionLedger;
    private final PaymentCallbackReceiptRepository paymentCallbacks;
    private final PaymentReconciliationRepository paymentReconciliations;
    private final PaymentStatusHistoryRepository paymentHistory;
    private final BookingRepository bookings;
    private final PaymentTransactionRepository payments;
    private final PayoutRepository payouts;
    private final PayoutHistoryRepository payoutHistory;
    private final RefundRequestRepository refunds;
    private final RefundHistoryRepository refundHistory;
    private final DisputeCaseRepository disputes;
    private final DisputeHistoryRepository disputeHistory;
    private final SupportCategoryRepository supportCategories;
    private final SupportPriorityRepository supportPriorities;
    private final SupportTicketRepository supportTickets;
    private final SupportTicketHistoryRepository supportTicketHistory;
    private final WarrantyPolicyRepository warrantyPolicies;
    private final NotificationRuleRepository notificationRules;
    private final NotificationTemplateRepository notificationTemplates;
    private final NotificationDeliveryRepository notificationDeliveries;
    private final PlatformAnnouncementRepository announcements;
    private final CustomerReviewRepository reviews;
    private final ReviewReportRepository reviewReports;
    private final PromotionRepository promotions;
    private final CacheManager cacheManager;

    public AdminDemoDataSeeder(MongoTemplate mongo,
                               PasswordEncoder passwordEncoder,
                               UserAccountRepository users,
                               AdminAuditRepository audits,
                               ManagerProfileRepository managerProfiles,
                               AccessRoleRepository accessRoles,
                               UserAccessRoleRepository userAccessRoles,
                               LocationRepository locations,
                               ServiceOfferingRepository services,
                               ServicePricingVersionRepository pricingVersions,
                               ProviderPublicProfileRepository profiles,
                               ProviderServiceCapabilityRepository capabilities,
                               ProviderAreaAvailabilityRepository areaAvailability,
                               ServiceAreaCoverageRepository serviceAreaCoverages,
                               QuotationRepository quotations,
                               QuotationPolicyRepository quotationPolicies,
                               QuotationStatusHistoryRepository quotationHistory,
                               CommissionRuleRepository commissionRules,
                               CommissionLedgerRepository commissionLedger,
                               PaymentCallbackReceiptRepository paymentCallbacks,
                               PaymentReconciliationRepository paymentReconciliations,
                               PaymentStatusHistoryRepository paymentHistory,
                               BookingRepository bookings,
                               PaymentTransactionRepository payments,
                               PayoutRepository payouts,
                               PayoutHistoryRepository payoutHistory,
                               RefundRequestRepository refunds,
                               RefundHistoryRepository refundHistory,
                               DisputeCaseRepository disputes,
                               DisputeHistoryRepository disputeHistory,
                               SupportCategoryRepository supportCategories,
                               SupportPriorityRepository supportPriorities,
                               SupportTicketRepository supportTickets,
                               SupportTicketHistoryRepository supportTicketHistory,
                               WarrantyPolicyRepository warrantyPolicies,
                               NotificationRuleRepository notificationRules,
                               NotificationTemplateRepository notificationTemplates,
                               NotificationDeliveryRepository notificationDeliveries,
                               PlatformAnnouncementRepository announcements,
                               CustomerReviewRepository reviews,
                               ReviewReportRepository reviewReports,
                               PromotionRepository promotions,
                               CacheManager cacheManager) {
        this.mongo = mongo;
        this.passwordEncoder = passwordEncoder;
        this.users = users;
        this.audits = audits;
        this.managerProfiles = managerProfiles;
        this.accessRoles = accessRoles;
        this.userAccessRoles = userAccessRoles;
        this.locations = locations;
        this.services = services;
        this.pricingVersions = pricingVersions;
        this.profiles = profiles;
        this.capabilities = capabilities;
        this.areaAvailability = areaAvailability;
        this.serviceAreaCoverages = serviceAreaCoverages;
        this.quotations = quotations;
        this.quotationPolicies = quotationPolicies;
        this.quotationHistory = quotationHistory;
        this.commissionRules = commissionRules;
        this.commissionLedger = commissionLedger;
        this.paymentCallbacks = paymentCallbacks;
        this.paymentReconciliations = paymentReconciliations;
        this.paymentHistory = paymentHistory;
        this.bookings = bookings;
        this.payments = payments;
        this.payouts = payouts;
        this.payoutHistory = payoutHistory;
        this.refunds = refunds;
        this.refundHistory = refundHistory;
        this.disputes = disputes;
        this.disputeHistory = disputeHistory;
        this.supportCategories = supportCategories;
        this.supportPriorities = supportPriorities;
        this.supportTickets = supportTickets;
        this.supportTicketHistory = supportTicketHistory;
        this.warrantyPolicies = warrantyPolicies;
        this.notificationRules = notificationRules;
        this.notificationTemplates = notificationTemplates;
        this.notificationDeliveries = notificationDeliveries;
        this.announcements = announcements;
        this.reviews = reviews;
        this.reviewReports = reviewReports;
        this.promotions = promotions;
        this.cacheManager = cacheManager;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<ServiceOffering> activeServices = services.findAll().stream()
                    .filter(ServiceOffering::isActive).toList();
            List<LocationNode> divisions = locations.findByLevelAndActiveTrueOrderByNameAsc(LocationLevel.DIVISION);
            if (activeServices.isEmpty() || divisions.isEmpty()) {
                log.warn("Demo data seeder skipped: services or divisions are not seeded yet.");
                return;
            }

            Instant now = Instant.now();
            String encodedPass = passwordEncoder.encode(UUID.randomUUID().toString());
            seedStaffTeam(encodedPass, now, activeServices, divisions);
            seedLocationHierarchy(divisions);
            seedServiceCoverage(divisions);
            seedPricingVersions(activeServices);
            seedQuotationDemo();
            seedFinanceReviewDemo(activeServices, now);
            seedDisputeHistory();
            seedWarrantyPolicy(activeServices);
            seedNotificationDefaults(now);
            seedSupportHistory();
            evictCaches();
            if (bookings.count() > 0) {
                log.info("Seeded demo staff accounts and assignments; skipped transactional demo records because bookings already exist.");
                return;
            }
            UUID systemActorId = users.findAll().stream()
                    .filter(u -> u.getRole() == Role.ADMIN)
                    .map(UserAccount::getId)
                    .findFirst()
                    .orElseGet(UUID::randomUUID);

            // 1. Seed diverse Bangladeshi user accounts across all roles
            List<UserAccount> customers = seedCustomers(encodedPass, now);
            List<UserAccount> activeProviders = seedProviders(encodedPass, now, activeServices, divisions);
            // 2. Platform default commission rule (15%)
            CommissionRule defaultRule = seedCommissionRule(systemActorId);

            // 3. Seed realistic bookings, payments, commission ledger, refunds, disputes, reviews
            seedOperationsData(customers, activeProviders, activeServices, divisions, defaultRule, systemActorId, now);

            // 4. Seed payout requests (pending + completed)
            seedPayouts(activeProviders, now);

            // 5. Seed support categories, priorities & tickets
            seedSupportTickets(customers, now);

            // 6. Seed active promotional coupons (shows live on homepage promo card too)
            seedPromotions(systemActorId);

            // 7. Evict caches so Admin Overview & homepage immediately read fresh DB data
            evictCaches();
            log.info("Seeded BashaBondhu MongoDB demo dataset for Admin Overview and discovery pages.");
        } catch (RuntimeException ex) {
            log.warn("Demo data seeding encountered an issue and stopped safely: {}", ex.getMessage());
        }
    }

    private List<UserAccount> seedCustomers(String encodedPass, Instant now) {
        record SeedCustomer(String name, String email, int daysAgo) {}
        List<SeedCustomer> specs = List.of(
                new SeedCustomer("Rafi Ahmed", "rafi.ahmed@demo.bashabondhu.local", 310),
                new SeedCustomer("Nusrat Jahan", "nusrat.jahan@demo.bashabondhu.local", 275),
                new SeedCustomer("Tahmid Hossain", "tahmid.hossain@demo.bashabondhu.local", 240),
                new SeedCustomer("Farhana Islam", "farhana.islam@demo.bashabondhu.local", 205),
                new SeedCustomer("Mahfuz Rahman", "mahfuz.rahman@demo.bashabondhu.local", 175),
                new SeedCustomer("Sadia Sultana", "sadia.sultana@demo.bashabondhu.local", 140),
                new SeedCustomer("Imran Chowdhury", "imran.chowdhury@demo.bashabondhu.local", 110),
                new SeedCustomer("Tasnim Akter", "tasnim.akter@demo.bashabondhu.local", 80),
                new SeedCustomer("Ashikur Karim", "ashikur.karim@demo.bashabondhu.local", 52),
                new SeedCustomer("Lamia Ferdous", "lamia.ferdous@demo.bashabondhu.local", 30),
                new SeedCustomer("Sajid Hasan", "sajid.hasan@demo.bashabondhu.local", 14),
                new SeedCustomer("Maliha Zaman", "maliha.zaman@demo.bashabondhu.local", 5)
        );
        List<UserAccount> result = new ArrayList<>();
        for (SeedCustomer s : specs) {
            UserAccount acc = upsertUser(s.name(), s.email(), encodedPass, Role.CUSTOMER, AccountStatus.ACTIVE,
                    now.minus(s.daysAgo(), ChronoUnit.DAYS));
            result.add(acc);
        }
        return result;
    }

    private List<UserAccount> seedProviders(String encodedPass, Instant now,
                                            List<ServiceOffering> activeServices,
                                            List<LocationNode> divisions) {
        record SeedProvider(String name, String email, AccountStatus status, int expYears, String intro,
                            List<String> skills, int daysAgo) {}
        List<SeedProvider> specs = List.of(
                new SeedProvider("Rafiqul Islam", "rafiqul.islam@demo.bashabondhu.local", AccountStatus.ACTIVE, 7,
                        "Senior AC servicing and electrical troubleshooting specialist across Dhaka.",
                        List.of("AC Jet Wash", "Gas Refill Check", "Wiring Repair"), 290),
                new SeedProvider("Md. Sohel Rana", "sohel.rana@demo.bashabondhu.local", AccountStatus.ACTIVE, 6,
                        "Licensed plumber specializing in leak detection, valve replacement, and sanitary fittings.",
                        List.of("Leak Repair", "Pipe Fitting", "Bathroom Fixtures"), 250),
                new SeedProvider("Tanvir Ahmed", "tanvir.ahmed@demo.bashabondhu.local", AccountStatus.ACTIVE, 5,
                        "Electrical safety expert for breaker panels, ceiling fans, and switchboard repairs.",
                        List.of("Circuit Breaker", "Switchboard", "Fan Installation"), 215),
                new SeedProvider("Sadia Akter", "sadia.akter@demo.bashabondhu.local", AccountStatus.ACTIVE, 4,
                        "Trained home cleaning lead delivering spotless kitchen, bathroom, and apartment deep cleans.",
                        List.of("Deep Cleaning", "Kitchen Degreasing", "Sofa Wash"), 160),
                new SeedProvider("Kamrul Hasan", "kamrul.hasan@demo.bashabondhu.local", AccountStatus.ACTIVE, 8,
                        "Experienced carpenter and door/lock technician for residential and office interiors.",
                        List.of("Door Alignment", "Lock Repair", "Shelf Mounting"), 130),
                new SeedProvider("Mizanur Rahman", "mizanur.rahman@demo.bashabondhu.local", AccountStatus.ACTIVE, 5,
                        "Home shifting, painting, and refrigerator inspection coordinator.",
                        List.of("Interior Painting", "Home Shifting", "Appliance Check"), 95),
                // Pending verification providers
                new SeedProvider("Foysal Mahmud", "foysal.mahmud@demo.bashabondhu.local", AccountStatus.PENDING_VERIFICATION, 3,
                        "Electrical technician awaiting NID verification.",
                        List.of("Wiring", "Light Fixture"), 12),
                new SeedProvider("Rezaul Karim", "rezaul.karim@demo.bashabondhu.local", AccountStatus.PENDING_VERIFICATION, 4,
                        "Plumbing specialist awaiting document review.",
                        List.of("Water Line", "Faucet"), 6),
                // Suspended provider
                new SeedProvider("Jubayer Alam", "jubayer.alam@demo.bashabondhu.local", AccountStatus.SUSPENDED, 2,
                        "Account temporarily suspended pending quality review.",
                        List.of("General Maintenance"), 190)
        );

        List<UserAccount> active = new ArrayList<>();
        LocationNode dhaka = findDivision(divisions, "dhaka");
        LocationNode ctg = findDivision(divisions, "chattogram");
        LocationNode sylhet = findDivision(divisions, "sylhet");

        List<ProviderPublicProfile.WorkingScheduleSlot> standardWeek = List.of(
                new ProviderPublicProfile.WorkingScheduleSlot(DayOfWeek.SATURDAY, LocalTime.of(9, 0), LocalTime.of(20, 0), true),
                new ProviderPublicProfile.WorkingScheduleSlot(DayOfWeek.SUNDAY, LocalTime.of(9, 0), LocalTime.of(20, 0), true),
                new ProviderPublicProfile.WorkingScheduleSlot(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(20, 0), true),
                new ProviderPublicProfile.WorkingScheduleSlot(DayOfWeek.TUESDAY, LocalTime.of(9, 0), LocalTime.of(20, 0), true),
                new ProviderPublicProfile.WorkingScheduleSlot(DayOfWeek.WEDNESDAY, LocalTime.of(9, 0), LocalTime.of(20, 0), true),
                new ProviderPublicProfile.WorkingScheduleSlot(DayOfWeek.THURSDAY, LocalTime.of(9, 0), LocalTime.of(20, 0), true),
                new ProviderPublicProfile.WorkingScheduleSlot(DayOfWeek.FRIDAY, LocalTime.of(14, 0), LocalTime.of(20, 0), true)
        );

        for (int i = 0; i < specs.size(); i++) {
            SeedProvider s = specs.get(i);
            UserAccount acc = upsertUser(s.name(), s.email(), encodedPass, Role.PROVIDER, s.status(),
                    now.minus(s.daysAgo(), ChronoUnit.DAYS));

            if (profiles.findById(acc.getId()).isEmpty()) {
                ProviderPublicProfile profile = new ProviderPublicProfile(acc.getId());
                profile.update(s.name(), null, s.intro(), s.expYears(), "Trade Diploma & Safety Certified",
                        List.of("Bangla", "English"), s.status() == AccountStatus.ACTIVE,
                        s.skills(), standardWeek, List.of(), List.of());
                profiles.save(profile);
            }

            if (s.status() == AccountStatus.ACTIVE) {
                active.add(acc);
                // Assign active service area (mostly Dhaka + CTG/Sylhet so coverage map has real providers!)
                List<LocationNode> targetDivs = new ArrayList<>();
                if (dhaka != null) targetDivs.add(dhaka);
                if (i % 2 == 0 && ctg != null) targetDivs.add(ctg);
                if (i % 3 == 0 && sylhet != null) targetDivs.add(sylhet);
                for (LocationNode div : targetDivs) {
                    if (areaAvailability.findByProviderIdAndLocationId(acc.getId(), div.getId()).isEmpty()) {
                        areaAvailability.save(new ProviderAreaAvailability(acc.getId(), div.getId(), true));
                    }
                }
                // Approve 2–3 services per provider
                for (int j = 0; j < Math.min(3, activeServices.size()); j++) {
                    ServiceOffering svc = activeServices.get((i + j) % activeServices.size());
                    if (capabilities.findByProviderIdAndServiceId(acc.getId(), svc.getId()).isEmpty()) {
                        ProviderServiceCapability cap = new ProviderServiceCapability(
                                acc.getId(), svc.getId(), s.expYears(),
                                svc.getStartingPrice() == null ? new BigDecimal("1200") : svc.getStartingPrice(), true);
                        cap.decide(ProviderCapabilityStatus.APPROVED, "Verified demo capability");
                        capabilities.save(cap);
                    }
                }
            }
        }
        return active;
    }

    private void seedStaffTeam(String encodedPass, Instant now, List<ServiceOffering> activeServices,
                               List<LocationNode> divisions) {
        List<String> categories = activeServices.stream().map(ServiceOffering::getCategorySlug).distinct().toList();
        List<String> regions = divisions.stream().map(LocationNode::getCode).toList();
        UserAccount sharmin = upsertUser("Sharmin Nahar", "sharmin.manager@demo.bashabondhu.local", encodedPass,
                Role.SERVICE_MANAGER, AccountStatus.ACTIVE, now.minus(260, ChronoUnit.DAYS));
        UserAccount ariful = upsertUser("Ariful Haque", "ariful.manager@demo.bashabondhu.local", encodedPass,
                Role.SERVICE_MANAGER, AccountStatus.ACTIVE, now.minus(185, ChronoUnit.DAYS));
        managerProfiles.findById(sharmin.getId()).orElseGet(() -> managerProfiles.save(new ManagerProfile(
                sharmin.getId(), Set.copyOf(categories), Set.copyOf(regions.subList(0, Math.max(1, (regions.size() + 1) / 2))),
                Set.of(ManagerPermission.BOOKINGS_VIEW, ManagerPermission.BOOKINGS_MANAGE,
                        ManagerPermission.SERVICES_VIEW, ManagerPermission.PROVIDERS_VIEW, ManagerPermission.REPORTS_VIEW))));
        managerProfiles.findById(ariful.getId()).orElseGet(() -> managerProfiles.save(new ManagerProfile(
                ariful.getId(), Set.copyOf(categories), Set.copyOf(regions.subList(Math.max(0, (regions.size() + 1) / 2), regions.size())),
                Set.of(ManagerPermission.BOOKINGS_VIEW, ManagerPermission.QUOTATIONS_REVIEW,
                        ManagerPermission.COMPLAINTS_VIEW, ManagerPermission.SERVICE_AREAS_VIEW, ManagerPermission.REPORTS_VIEW))));
        UserAccount rakibul = upsertUser("Rakibul Islam", "rakibul.operator@demo.bashabondhu.local", encodedPass,
                Role.REGIONAL_OPERATOR, AccountStatus.ACTIVE, now.minus(230, ChronoUnit.DAYS));
        UserAccount mehedi = upsertUser("Mehedi Hasan", "mehedi.operator@demo.bashabondhu.local", encodedPass,
                Role.REGIONAL_OPERATOR, AccountStatus.ACTIVE, now.minus(150, ChronoUnit.DAYS));
        int split = Math.max(1, (divisions.size() + 1) / 2);
        for (int i = 0; i < divisions.size(); i++) {
            LocationNode division = divisions.get(i);
            UserAccount operator = i < split ? rakibul : mehedi;
            if (division.getRegionalOperatorId() == null) {
                division.update(division.getName(), division.getCode(), operator.getId());
                locations.save(division);
            }
        }
        UserAccount sumaiya = upsertUser("Sumaiya Khan", "sumaiya.support@demo.bashabondhu.local", encodedPass,
                Role.SUPPORT_AGENT, AccountStatus.ACTIVE, now.minus(210, ChronoUnit.DAYS));
        upsertUser("Nafis Iqbal", "nafis.support@demo.bashabondhu.local", encodedPass,
                Role.SUPPORT_AGENT, AccountStatus.ACTIVE, now.minus(120, ChronoUnit.DAYS));

        AccessRole regionalRole = accessRoles.findByNameIgnoreCase("Demo Regional Operations")
                .orElseGet(() -> accessRoles.save(new AccessRole("Demo Regional Operations",
                        "Example least-scope role for regional operations.",
                        Set.of(AccessPermission.LOCATION_MANAGE, AccessPermission.SERVICE_AREA_MANAGE,
                                AccessPermission.BOOKING_VIEW, AccessPermission.REPORT_VIEW))));
        AccessRole supportRole = accessRoles.findByNameIgnoreCase("Demo Support Review")
                .orElseGet(() -> accessRoles.save(new AccessRole("Demo Support Review",
                        "Example role for support ticket and account review.",
                        Set.of(AccessPermission.SUPPORT_MANAGE, AccessPermission.USER_VIEW))));
        UUID actorId = users.findAll().stream().filter(user -> user.getRole() == Role.ADMIN)
                .map(UserAccount::getId).findFirst().orElse(rakibul.getId());
        assignDemoRole(rakibul, regionalRole, actorId);
        assignDemoRole(sumaiya, supportRole, actorId);
    }

    private void assignDemoRole(UserAccount user, AccessRole role, UUID actorId) {
        if (!userAccessRoles.existsByUserIdAndRoleId(user.getId(), role.getId())) {
            userAccessRoles.save(new UserAccessRole(user.getId(), role.getId(), actorId));
        }
    }

    private void seedLocationHierarchy(List<LocationNode> divisions) {
        LocationNode dhakaDivision = divisions.stream().filter(item -> item.getCode().equalsIgnoreCase("BD-DHA"))
                .findFirst().orElse(null);
        if (dhakaDivision == null) return;
        LocationNode dhakaDistrict = locations.findByParentIdAndCodeIgnoreCase(dhakaDivision.getId(), "dhaka")
                .orElse(null);
        if (dhakaDistrict == null) return;
        Map<String, LocationNode> seeded = new HashMap<>();
        seeded.put("dhaka", dhakaDistrict);
        ClassPathResource resource = new ClassPathResource("data/demo-location-hierarchy.tsv");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) { header = false; continue; }
                if (line.isBlank()) continue;
                String[] cells = line.split("\\t", -1);
                if (cells.length != 4) throw new IllegalStateException("Malformed demo location row: " + line);
                LocationNode parent = seeded.get(cells[2]);
                if (parent == null) throw new IllegalStateException("Demo location parent is missing: " + cells[2]);
                LocationNode node = ensureLocation(parent, cells[3], cells[1], LocationLevel.valueOf(cells[0]));
                seeded.put(cells[1], node);
            }
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Unable to read local demo location hierarchy.", exception);
        }
    }

    private void seedServiceCoverage(List<LocationNode> divisions) {
        LocationNode dhaka = divisions.stream().filter(item -> item.getCode().equalsIgnoreCase("BD-DHA"))
                .findFirst().orElse(null);
        LocationNode chattogram = divisions.stream().filter(item -> item.getCode().equalsIgnoreCase("BD-CTG"))
                .findFirst().orElse(null);
        if (dhaka == null) return;
        LocationNode dhakaDistrict = locations.findByParentIdAndCodeIgnoreCase(dhaka.getId(), "dhaka").orElse(null);
        UserAccount manager = users.findByEmailIgnoreCase("sharmin.manager@demo.bashabondhu.local").orElse(null);
        UserAccount operator = users.findByEmailIgnoreCase("rakibul.operator@demo.bashabondhu.local").orElse(null);
        UUID managerId = manager == null ? null : manager.getId();
        UUID operatorId = operator == null ? null : operator.getId();
        ensureCoverage(dhaka, ServiceCoverageStatus.ACTIVE, managerId, operatorId);
        if (chattogram != null) ensureCoverage(chattogram, ServiceCoverageStatus.ACTIVE, null, null);
        if (dhakaDistrict != null) {
            ensureCoverage(dhakaDistrict, ServiceCoverageStatus.ACTIVE, managerId, operatorId);
            LocationNode thana = locations.findByParentIdAndCodeIgnoreCase(dhakaDistrict.getId(), "dhanmondi").orElse(null);
            if (thana != null) {
                ensureCoverage(thana, ServiceCoverageStatus.COMING_SOON, managerId, operatorId);
                LocationNode ward = locations.findByParentIdAndCodeIgnoreCase(thana.getId(), "ward-15").orElse(null);
                if (ward != null) {
                    LocationNode locality = locations.findByParentIdAndCodeIgnoreCase(ward.getId(), "dhanmondi-residential").orElse(null);
                    if (locality != null) ensureCoverage(locality, ServiceCoverageStatus.NOT_AVAILABLE, managerId, operatorId);
                }
            }
        }
    }

    private void ensureCoverage(LocationNode location, ServiceCoverageStatus status, UUID managerId, UUID operatorId) {
        if (serviceAreaCoverages.findByLocationId(location.getId()).isPresent()) return;
        ServiceAreaCoverage coverage = new ServiceAreaCoverage(location.getId(),
                status == ServiceCoverageStatus.ACTIVE, managerId, operatorId);
        coverage.update(status, managerId, operatorId);
        serviceAreaCoverages.save(coverage);
    }

    private void seedPricingVersions(List<ServiceOffering> activeServices) {
        LocalDate effectiveFrom = LocalDate.of(2026, 1, 1);
        UUID actorId = users.findAll().stream().filter(user -> user.getRole() == Role.ADMIN)
                .map(UserAccount::getId).findFirst().orElse(new UUID(0, 1));
        LocationNode dhaka = locations.findByLevelAndActiveTrueOrderByNameAsc(LocationLevel.DIVISION).stream()
                .filter(item -> item.getCode().equalsIgnoreCase("BD-DHA")).findFirst().orElse(null);
        for (ServiceOffering service : activeServices) {
            if (pricingVersions.existsByServiceIdAndEffectiveFrom(service.getId(), effectiveFrom)) continue;
            BigDecimal base = service.getStartingPrice() == null || service.getStartingPrice().signum() <= 0
                    ? new BigDecimal("1500.00") : service.getStartingPrice();
            BigDecimal minimum = base.multiply(new BigDecimal("0.75")).setScale(2, RoundingMode.HALF_UP);
            BigDecimal inspection = service.getPricingMethod() == com.bashabondhu.catalog.domain.PricingMethod.INSPECTION_REQUIRED
                    ? new BigDecimal("300.00") : BigDecimal.ZERO.setScale(2);
            List<PricingRegionalAdjustment> regional = dhaka == null ? List.of() : List.of(
                    new PricingRegionalAdjustment(dhaka.getId(), PricingAdjustmentMode.PERCENTAGE,
                            new BigDecimal("5.00"), "Demo Dhaka regional adjustment"));
            String reason = "Idempotent demo baseline pricing seed";
            ServicePricingVersion version = pricingVersions.save(new ServicePricingVersion(service.getId(), effectiveFrom,
                    base, minimum, service.getStartingPrice(), inspection,
                    List.of(new PricingAdditionalCharge("After-hours service", new BigDecimal("250.00"))),
                    regional, actorId, reason));
            audits.save(new AdminAuditRecord(actorId, "PRICING_VERSION_SEEDED", "SERVICE_PRICING",
                    version.getId().toString(), null, "service=" + service.getSlug() + "; effectiveFrom="
                    + effectiveFrom + "; reason=" + reason, "demo-seeder"));
        }
    }

    private void seedQuotationDemo() {
        UUID actorId = users.findAll().stream().filter(user -> user.getRole() == Role.ADMIN)
                .map(UserAccount::getId).findFirst().orElse(new UUID(0, 1));
        quotationPolicies.findById(1).orElseGet(() -> quotationPolicies.save(new QuotationPolicy(7, 100, true, actorId)));
        if (quotations.count() > 0) return;
        Booking booking = bookings.findAll().stream()
                .filter(item -> item.getCustomerId() != null && item.getProviderId() != null
                        && item.getServiceId() != null && item.getLocationId() != null)
                .filter(item -> item.getStatus() == BookingStatus.PENDING
                        || item.getStatus() == BookingStatus.CONFIRMED
                        || item.getStatus() == BookingStatus.PROVIDER_ASSIGNED)
                .findFirst().orElse(null);
        if (booking == null) return;
        BigDecimal amount = booking.getBookingValue() == null || booking.getBookingValue().signum() <= 0
                ? new BigDecimal("1800.00") : booking.getBookingValue();
        BigDecimal labor = amount.multiply(new BigDecimal("0.75")).setScale(2, RoundingMode.HALF_UP);
        BigDecimal material = amount.subtract(labor);
        Quotation quote = new Quotation("Q-DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT),
                booking.getId(), booking.getCustomerId(), booking.getProviderId(), booking.getServiceId(),
                booking.getLocationId(), labor, material, BigDecimal.ZERO.setScale(2),
                "Demo itemized quotation for the requested home service.", 120,
                "Demo quotation valid for seven days; materials are listed separately.");
        quote.submit(Instant.now().plus(7, ChronoUnit.DAYS));
        quote = quotations.save(quote);
        quotationHistory.save(new QuotationStatusHistory(quote.getId(), QuotationStatus.DRAFT,
                QuotationStatus.SUBMITTED, "Demo quotation submitted for Admin review.", booking.getProviderId()));
    }

    private void seedFinanceReviewDemo(List<ServiceOffering> activeServices, Instant now) {
        UUID actorId = users.findAll().stream().filter(user -> user.getRole() == Role.ADMIN)
                .map(UserAccount::getId).findFirst().orElse(new UUID(0, 1));
        LocalDate effectiveFrom = LocalDate.of(2026, 1, 1);
        activeServices.stream().findFirst().ifPresent(service -> {
            if (!commissionRules.existsByScopeAndScopeTargetIdAndEffectiveFrom(
                    CommissionScope.SERVICE, service.getId(), effectiveFrom)) {
                CommissionRule rule = commissionRules.save(new CommissionRule(CommissionScope.SERVICE, service.getId(),
                        new BigDecimal("12.50"), effectiveFrom, actorId, "Demo service-specific commission rule"));
                audits.save(new AdminAuditRecord(actorId, "COMMISSION_RULE_SEEDED", "COMMISSION_RULE",
                        rule.getId().toString(), null, "SERVICE=" + service.getId() + "; rate=12.50; effectiveFrom="
                        + effectiveFrom + "; reason=" + rule.getReason(), "demo-seeder"));
            }
        });
        users.findAll().stream().filter(user -> user.getRole() == Role.PROVIDER && user.getStatus() == AccountStatus.ACTIVE)
                .findFirst().ifPresent(provider -> {
                    if (!commissionRules.existsByScopeAndScopeTargetIdAndEffectiveFrom(
                            CommissionScope.PROVIDER, provider.getId(), effectiveFrom)) {
                        CommissionRule rule = commissionRules.save(new CommissionRule(CommissionScope.PROVIDER,
                                provider.getId(), new BigDecimal("10.00"), effectiveFrom, actorId,
                                "Demo authorized provider-specific commission rule"));
                        audits.save(new AdminAuditRecord(actorId, "COMMISSION_RULE_SEEDED", "COMMISSION_RULE",
                                rule.getId().toString(), null, "PROVIDER=" + provider.getId() + "; rate=10.00; effectiveFrom="
                                + effectiveFrom + "; reason=" + rule.getReason(), "demo-seeder"));
                    }
                });

        List<PaymentTransaction> transactions = new ArrayList<>(payments.findAll());
        if (transactions.stream().noneMatch(payment -> payment.getStatus() == PaymentStatus.FAILED)) {
            bookings.findAll().stream().filter(booking -> booking.getCustomerId() != null)
                    .findFirst().ifPresent(booking -> {
                        PaymentTransaction failed = payments.save(new PaymentTransaction("TXN-DEMO-FAILED-01",
                                booking.getId(), booking.getCustomerId(), new BigDecimal("850.00"), "BDT",
                                "bKash", "DEMO_GATEWAY", "DEMO-GW-FAILED-01", PaymentStatus.FAILED,
                                "Demo gateway timeout; awaiting reconciliation."));
                        transactions.add(failed);
                    });
        }
        for (PaymentTransaction payment : transactions) {
            if (paymentHistory.findByPaymentIdOrderByOccurredAtDesc(payment.getId()).isEmpty()) {
                paymentHistory.save(new PaymentStatusHistory(payment.getId(), null, payment.getStatus(),
                        "Demo transaction status snapshot.", actorId));
            }
        }
        if (paymentCallbacks.count() == 0) {
            transactions.stream().filter(payment -> payment.getStatus() == PaymentStatus.SUCCEEDED
                    || payment.getStatus() == PaymentStatus.PAID).findFirst().ifPresent(payment -> {
                String event = "evt_demo_" + payment.getTransactionId();
                paymentCallbacks.save(new PaymentCallbackReceipt(payment.getId(), payment.getGateway(), event, false));
                paymentCallbacks.save(new PaymentCallbackReceipt(payment.getId(), payment.getGateway(), event, true));
            });
        }
        if (paymentReconciliations.count() == 0) {
            transactions.stream().filter(payment -> payment.getGatewayReference() != null
                    && !payment.getGatewayReference().isBlank())
                    .sorted((left, right) -> Boolean.compare(right.getStatus() == PaymentStatus.FAILED,
                            left.getStatus() == PaymentStatus.FAILED))
                    .findFirst().ifPresent(payment -> paymentReconciliations.save(new PaymentReconciliation(
                            payment.getId(), payment.getGatewayReference(), payment.getStatus().name(), "MATCHED",
                            "Demo reconciliation against the stored gateway reference.", actorId)));
        }

        for (PayoutRequest payout : payouts.findAll()) {
            if (payoutHistory.findByPayoutIdOrderByOccurredAtDesc(payout.getId()).isEmpty()) {
                payoutHistory.save(new PayoutHistory(payout.getId(), null, payout.getStatus(),
                        "Demo payout history snapshot.", payout.getTransferReference(), actorId));
            }
        }
        for (RefundRequest refund : refunds.findAll()) {
            if (refundHistory.findByRefundIdOrderByOccurredAtDesc(refund.getId()).isEmpty()) {
                refundHistory.save(new RefundHistory(refund.getId(), null, refund.getStatus(),
                        "Demo refund history snapshot.", refund.getExecutionReference(), actorId));
            }
        }
        if (reviewReports.count() == 0) {
            UserAccount reporter = users.findByEmailIgnoreCase("rafi.ahmed@demo.bashabondhu.local").orElse(null);
            reviews.findAll().stream().findFirst().ifPresent(review -> {
                UUID reporterId = reporter == null ? review.getCustomerId() : reporter.getId();
                reviewReports.save(new ReviewReport(review.getId(), reporterId, "POLICY_REVIEW",
                        "Demo report submitted for Admin policy review."));
            });
        }
    }

    private void seedDisputeHistory() {
        UUID actorId = users.findAll().stream().filter(user -> user.getRole() == Role.ADMIN)
                .map(UserAccount::getId).findFirst().orElse(new UUID(0, 1));
        for (DisputeCase dispute : disputes.findAll()) {
            if (disputeHistory.findByDisputeIdOrderByOccurredAtDesc(dispute.getId()).isEmpty()) {
                disputeHistory.save(new DisputeHistory(dispute.getId(), "DEMO_CASE_SNAPSHOT", null,
                        dispute.getStatus().name(), "Demo dispute history entry.", actorId));
            }
        }
    }

    private void seedWarrantyPolicy(List<ServiceOffering> activeServices) {
        UUID actorId = users.findAll().stream().filter(user -> user.getRole() == Role.ADMIN)
                .map(UserAccount::getId).findFirst().orElse(new UUID(0, 1));
        activeServices.stream().findFirst().ifPresent(service -> {
            if (warrantyPolicies.findByServiceId(service.getId()).isEmpty()) {
                WarrantyPolicy policy = warrantyPolicies.save(new WarrantyPolicy(service.getId(), 30,
                        "Demo policy: workmanship defects reported within 30 days are reviewed. Parts and misuse are excluded.",
                        LocalDate.of(2026, 1, 1), true, actorId));
                audits.save(new AdminAuditRecord(actorId, "WARRANTY_POLICY_SEEDED", "WARRANTY_POLICY",
                        policy.getId().toString(), null, "service=" + service.getId() + "; durationDays=30; effectiveFrom="
                        + policy.getEffectiveFrom(), "demo-seeder"));
            }
        });
    }

    private void seedNotificationDefaults(Instant now) {
        UUID actorId = users.findAll().stream().filter(user -> user.getRole() == Role.ADMIN)
                .map(UserAccount::getId).findFirst().orElse(new UUID(0, 1));
        List<NotificationRule> rules = List.of(
                new NotificationRule(NotificationEvent.BOOKING_CREATED, NotificationChannel.IN_APP, true, actorId),
                new NotificationRule(NotificationEvent.BOOKING_CONFIRMED, NotificationChannel.EMAIL, true, actorId),
                new NotificationRule(NotificationEvent.PAYMENT_FAILED, NotificationChannel.EMAIL, true, actorId),
                new NotificationRule(NotificationEvent.PROVIDER_VERIFICATION, NotificationChannel.EMAIL, true, actorId),
                new NotificationRule(NotificationEvent.SERVICE_REMINDER, NotificationChannel.IN_APP, true, actorId),
                new NotificationRule(NotificationEvent.SERVICE_REMINDER, NotificationChannel.SMS, false, actorId));
        for (NotificationRule rule : rules) {
            if (notificationRules.findByEventTypeAndChannel(rule.getEventType(), rule.getChannel()).isEmpty()) {
                notificationRules.save(rule);
            }
        }
        List<NotificationTemplate> templates = List.of(
                new NotificationTemplate(NotificationEvent.BOOKING_CREATED, NotificationChannel.IN_APP,
                        "Booking received", null, "Your booking {{bookingReference}} has been received.", true, actorId),
                new NotificationTemplate(NotificationEvent.BOOKING_CONFIRMED, NotificationChannel.EMAIL,
                        "Booking confirmed", "Your service booking is confirmed",
                        "Booking {{bookingReference}} is confirmed for {{scheduledAt}}.", true, actorId),
                new NotificationTemplate(NotificationEvent.PAYMENT_FAILED, NotificationChannel.EMAIL,
                        "Payment failed", "Payment needs attention",
                        "Payment for {{bookingReference}} could not be confirmed. Contact support if you were charged.", true, actorId),
                new NotificationTemplate(NotificationEvent.PROVIDER_VERIFICATION, NotificationChannel.EMAIL,
                        "Provider verification update", "Your verification status changed",
                        "Your provider verification status is {{status}}.", true, actorId),
                new NotificationTemplate(NotificationEvent.SERVICE_REMINDER, NotificationChannel.IN_APP,
                        "Service reminder", null, "Reminder: your {{serviceName}} appointment is coming up.", true, actorId));
        for (NotificationTemplate template : templates) {
            if (notificationTemplates.findByEventTypeAndChannel(template.getEventType(), template.getChannel()).isEmpty()) {
                notificationTemplates.save(template);
            }
        }
        if (announcements.count() == 0) {
            announcements.save(new PlatformAnnouncement("Demo platform announcement",
                    "This draft demonstrates an in-app platform announcement. Review and publish it from Admin.",
                    Set.of(NotificationChannel.IN_APP), now.plus(1, ChronoUnit.DAYS),
                    now.plus(8, ChronoUnit.DAYS), actorId));
        }
        if (notificationDeliveries.count() == 0) {
            users.findByEmailIgnoreCase("rafi.ahmed@demo.bashabondhu.local").ifPresent(customer ->
                    notificationDeliveries.save(new NotificationDelivery(customer.getId(),
                            NotificationEvent.BOOKING_CREATED, NotificationChannel.IN_APP,
                            NotificationDeliveryStatus.QUEUED, "DEMO-NOTIFICATION-QUEUED", null)));
        }
    }

    private void seedSupportHistory() {
        UUID actorId = users.findAll().stream().filter(user -> user.getRole() == Role.ADMIN)
                .map(UserAccount::getId).findFirst().orElse(new UUID(0, 1));
        for (SupportTicket ticket : supportTickets.findAll()) {
            if (supportTicketHistory.findByTicketIdOrderByOccurredAtDesc(ticket.getId()).isEmpty()) {
                supportTicketHistory.save(new SupportTicketHistory(ticket.getId(), "DEMO_TICKET_SNAPSHOT", null,
                        ticket.getStatus().name(), "Demo support ticket history entry.", actorId));
            }
        }
    }

    private LocationNode ensureLocation(LocationNode parent, String name, String code, LocationLevel level) {
        return locations.findByParentIdAndCodeIgnoreCase(parent.getId(), code)
                .orElseGet(() -> locations.save(new LocationNode(parent.getId(), name, code, level, null)));
    }

    private CommissionRule seedCommissionRule(UUID actorId) {
        List<CommissionRule> existing = commissionRules.findAllByOrderByEffectiveFromDescCreatedAtDesc();
        if (!existing.isEmpty()) return existing.get(0);
        return commissionRules.save(new CommissionRule(
                CommissionScope.PLATFORM, null, COMMISSION_RATE,
                LocalDate.now().minusMonths(12), actorId, "Standard 15% platform commission"));
    }

    private void seedOperationsData(List<UserAccount> customers,
                                    List<UserAccount> activeProviders,
                                    List<ServiceOffering> activeServices,
                                    List<LocationNode> divisions,
                                    CommissionRule defaultRule,
                                    UUID actorId,
                                    Instant now) {
        record BookingSpec(int daysAgo, BookingStatus status, BigDecimal value, String method, Integer rating, String reviewBody) {}
        List<BookingSpec> specs = List.of(
                new BookingSpec(170, BookingStatus.COMPLETED, new BigDecimal("1800"), "bKash", 5, "Prompt arrival and thorough AC servicing. Cooling improved immediately."),
                new BookingSpec(155, BookingStatus.CLOSED, new BigDecimal("2500"), "Card", 5, "Deep cleaning team left the entire apartment spotless and fresh."),
                new BookingSpec(142, BookingStatus.COMPLETED, new BigDecimal("950"), "Nagad", 4, "Fixed our kitchen sink leak cleanly without any mess."),
                new BookingSpec(128, BookingStatus.CUSTOMER_CONFIRMED, new BigDecimal("1200"), "Cash", 5, "Fast electrical troubleshooting and clear pricing upfront."),
                new BookingSpec(116, BookingStatus.COMPLETED, new BigDecimal("4200"), "bKash", 4, "Very careful interior touch-up and floor protection."),
                new BookingSpec(105, BookingStatus.COMPLETED, new BigDecimal("650"), "Cash", 5, "Friendly technician, finished AC jet wash within an hour."),
                new BookingSpec(92, BookingStatus.CLOSED, new BigDecimal("3500"), "Nagad", 4, "Smooth apartment shifting with zero damaged items."),
                new BookingSpec(84, BookingStatus.CANCELLED, new BigDecimal("700"), "Cash", null, null),
                new BookingSpec(75, BookingStatus.COMPLETED, new BigDecimal("1450"), "bKash", 5, "Door lock replacement was quick and very neatly done."),
                new BookingSpec(66, BookingStatus.COMPLETED, new BigDecimal("2200"), "Card", 3, "Good work overall, arrived slightly later than the slot."),
                new BookingSpec(58, BookingStatus.COMPLETED, new BigDecimal("850"), "Rocket", 5, "Resolved breaker tripping fault permanently. Highly recommended."),
                new BookingSpec(49, BookingStatus.CUSTOMER_CONFIRMED, new BigDecimal("2800"), "bKash", 4, "Detailed bathroom and kitchen scrubbing, worth the price."),
                new BookingSpec(42, BookingStatus.COMPLETED, new BigDecimal("1600"), "Nagad", 5, "Polite staff and transparent spare parts billing."),
                new BookingSpec(34, BookingStatus.COMPLETED, new BigDecimal("1100"), "Cash", 4, "Mounted TV bracket and shelves cleanly with laser alignment."),
                new BookingSpec(27, BookingStatus.COMPLETED, new BigDecimal("1950"), "bKash", 5, "Great service quality and neat cleanup afterward."),
                new BookingSpec(21, BookingStatus.DISPUTED, new BigDecimal("1500"), "bKash", 2, "Issue returned a day later; waiting for warranty re-check."),
                new BookingSpec(16, BookingStatus.CONFIRMED, new BigDecimal("1250"), "Nagad", null, null),
                new BookingSpec(13, BookingStatus.PROVIDER_ASSIGNED, new BigDecimal("900"), "Cash", null, null),
                new BookingSpec(10, BookingStatus.IN_PROGRESS, new BigDecimal("2600"), "bKash", null, null),
                new BookingSpec(8, BookingStatus.CONFIRMED, new BigDecimal("1750"), "Card", null, null),
                new BookingSpec(6, BookingStatus.PENDING, new BigDecimal("800"), "Cash", null, null),
                new BookingSpec(4, BookingStatus.PENDING, new BigDecimal("2400"), "bKash", null, null),
                new BookingSpec(3, BookingStatus.CANCELLED, new BigDecimal("1300"), "Nagad", null, null),
                new BookingSpec(2, BookingStatus.COMPLETED, new BigDecimal("1350"), "bKash", 5, "Best home service booking experience in Dhaka so far!")
        );

        String[] addresses = {
                "House 14, Road 7, Dhanmondi, Dhaka",
                "Flat 4B, Block E, Banani, Dhaka",
                "Sector 11, Road 5, Uttara, Dhaka",
                "Nasirabad Housing, Chattogram",
                "Zindabazar Main Road, Sylhet",
                "Shaheb Bazar, Rajshahi",
                "Sonadanga Residential, Khulna",
                "Mirpur DOHS, Dhaka"
        };

        List<PaymentTransaction> completedPayments = new ArrayList<>();
        List<Booking> completedBookingList = new ArrayList<>();
        List<Booking> disputedBookingList = new ArrayList<>();

        for (int i = 0; i < specs.size(); i++) {
            BookingSpec sp = specs.get(i);
            UserAccount customer = customers.get(i % customers.size());
            UserAccount provider = activeProviders.get(i % activeProviders.size());
            ServiceOffering svc = activeServices.get(i % activeServices.size());
            LocationNode div = divisions.get(i % Math.min(divisions.size(), 6));
            Instant created = now.minus(sp.daysAgo(), ChronoUnit.DAYS);
            Instant scheduled = sp.status() == BookingStatus.PENDING || sp.status() == BookingStatus.CONFIRMED
                    ? now.plus(i % 5 + 1, ChronoUnit.DAYS)
                    : created.plus(1, ChronoUnit.DAYS);
            String ref = String.format("BB-DEMO-%04d", 1001 + i);

            Booking booking = new Booking(
                    ref, customer.getId(),
                    sp.status() == BookingStatus.PENDING ? null : provider.getId(),
                    svc.getId(), div.getId(), addresses[i % addresses.length],
                    scheduled, sp.value(), sp.status());
            booking.applyRequestDetails(BookingMethod.INSTANT_BOOKING, AddressLabel.HOME,
                    svc.getName(), "Demo request generated for platform overview metrics.", null,
                    null, i % 7 == 0, BigDecimal.ZERO);
            booking = bookings.save(booking);
            backdate("bookings", booking.getId(), "created_at", created);
            backdate("bookings", booking.getId(), "updated_at", created.plus(2, ChronoUnit.HOURS));

            boolean isCompleted = sp.status() == BookingStatus.COMPLETED
                    || sp.status() == BookingStatus.CUSTOMER_CONFIRMED
                    || sp.status() == BookingStatus.CLOSED;

            if (isCompleted || sp.status() == BookingStatus.DISPUTED || sp.status() == BookingStatus.CONFIRMED) {
                PaymentStatus payStatus = isCompleted
                        ? PaymentStatus.PAID
                        : sp.status() == BookingStatus.DISPUTED
                            ? PaymentStatus.PARTIALLY_REFUNDED
                            : PaymentStatus.PENDING;
                String txId = String.format("TXN-DEMO-%04d", 2001 + i);
                PaymentTransaction tx = payments.save(new PaymentTransaction(
                        txId, booking.getId(), customer.getId(), sp.value(), "BDT",
                        sp.method(), sp.method(), "GW-" + txId, payStatus, null));
                backdate("payment_transactions", tx.getId(), "created_at", created.plus(3, ChronoUnit.HOURS));
                backdate("payment_transactions", tx.getId(), "updated_at", created.plus(3, ChronoUnit.HOURS));

                if (isCompleted) {
                    completedPayments.add(tx);
                    completedBookingList.add(booking);
                    BigDecimal comm = sp.value().multiply(COMMISSION_RATE)
                            .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                    BigDecimal net = sp.value().subtract(comm);
                    CommissionLedgerEntry entry = commissionLedger.save(new CommissionLedgerEntry(
                            tx.getId(), booking.getId(), svc.getId(), provider.getId(), defaultRule.getId(),
                            sp.value(), COMMISSION_RATE, comm, net, "BDT", created.plus(4, ChronoUnit.HOURS)));
                    backdate("commission_ledger", entry.getId(), "recorded_at", created.plus(4, ChronoUnit.HOURS));
                }
            }

            if (sp.status() == BookingStatus.DISPUTED) {
                disputedBookingList.add(booking);
            }

            if (sp.rating() != null && sp.reviewBody() != null && booking.getProviderId() != null) {
                CustomerReview review = reviews.save(new CustomerReview(
                        booking.getId(), customer.getId(), booking.getProviderId(),
                        svc.getId(), sp.rating(), sp.reviewBody()));
                backdate("customer_reviews", review.getId(), "created_at", created.plus(6, ChronoUnit.HOURS));
                backdate("customer_reviews", review.getId(), "updated_at", created.plus(6, ChronoUnit.HOURS));
            }
        }

        // Seed 2 refunds (1 COMPLETED, 1 UNDER_REVIEW)
        if (!completedPayments.isEmpty()) {
            PaymentTransaction p1 = completedPayments.get(0);
            RefundRequest r1 = refunds.save(new RefundRequest(
                    "RFD-DEMO-101", p1.getId(), p1.getBookingId(), p1.getCustomerId(),
                    activeProviders.get(0).getId(), new BigDecimal("450"), "BDT",
                    "Partial service adjustment refund", null, null));
            r1.transition(RefundStatus.COMPLETED, "EX-RFD-101");
            refunds.save(r1);
        }
        if (completedPayments.size() > 1) {
            PaymentTransaction p2 = completedPayments.get(1);
            RefundRequest r2 = refunds.save(new RefundRequest(
                    "RFD-DEMO-102", p2.getId(), p2.getBookingId(), p2.getCustomerId(),
                    activeProviders.get(1).getId(), new BigDecimal("600"), "BDT",
                    "Delay compensation under review", null, null));
            r2.transition(RefundStatus.UNDER_REVIEW, null);
            refunds.save(r2);
        }

        // Seed 3 disputes (2 open/review, 1 resolved)
        if (!disputedBookingList.isEmpty()) {
            Booking db = disputedBookingList.get(0);
            DisputeCase d1 = disputes.save(new DisputeCase(
                    "DSP-DEMO-201", DisputeKind.BOOKING_DISPUTE, db.getId(), db.getCustomerId(),
                    db.getCustomerId(), db.getProviderId(), "SERVICE_QUALITY",
                    "Cooling dropped again 24 hours after servicing. Customer requested inspection."));
            d1.changeStatus(DisputeStatus.OPEN);
            disputes.save(d1);
        }
        if (!completedBookingList.isEmpty()) {
            Booking b1 = completedBookingList.get(completedBookingList.size() - 1);
            DisputeCase d2 = disputes.save(new DisputeCase(
                    "DSP-DEMO-202", DisputeKind.COMPLAINT, b1.getId(), b1.getCustomerId(),
                    b1.getCustomerId(), b1.getProviderId(), "SCHEDULING",
                    "Technician arrived 30 minutes past the confirmed window."));
            d2.changeStatus(DisputeStatus.UNDER_REVIEW);
            disputes.save(d2);

            if (completedBookingList.size() > 2) {
                Booking b2 = completedBookingList.get(2);
                DisputeCase d3 = disputes.save(new DisputeCase(
                        "DSP-DEMO-203", DisputeKind.COMPLAINT, b2.getId(), b2.getCustomerId(),
                        b2.getCustomerId(), b2.getProviderId(), "BILLING",
                        "Extra valve charge clarified with customer and accepted."));
                d3.decide(DisputeDecision.NO_VIOLATION, "Invoice matched approved quote.", actorId);
                disputes.save(d3);
            }
        }
    }

    private void seedPayouts(List<UserAccount> activeProviders, Instant now) {
        if (payouts.count() > 0 || activeProviders.size() < 4) return;
        record PayoutSpec(int providerIdx, BigDecimal amount, String method, PayoutStatus status, int daysAgo) {}
        List<PayoutSpec> specs = List.of(
                new PayoutSpec(0, new BigDecimal("4200"), "bKash", PayoutStatus.COMPLETED, 40),
                new PayoutSpec(1, new BigDecimal("3100"), "Bank", PayoutStatus.PAID, 28),
                new PayoutSpec(2, new BigDecimal("2650"), "Nagad", PayoutStatus.COMPLETED, 18),
                new PayoutSpec(0, new BigDecimal("1900"), "bKash", PayoutStatus.REQUESTED, 3),
                new PayoutSpec(3, new BigDecimal("2400"), "Nagad", PayoutStatus.APPROVED, 2)
        );
        for (int i = 0; i < specs.size(); i++) {
            PayoutSpec sp = specs.get(i);
            UserAccount p = activeProviders.get(sp.providerIdx() % activeProviders.size());
            PayoutRequest req = new PayoutRequest(
                    String.format("PAY-DEMO-%03d", 301 + i),
                    p.getId(), sp.amount(), "BDT", sp.method(), p.getFullName(), "****" + (1234 + i));
            req.verifyInformation(PayoutInformationStatus.VERIFIED);
            req.transition(sp.status(), sp.status() == PayoutStatus.COMPLETED || sp.status() == PayoutStatus.PAID
                    ? "TRF-" + (500 + i) : null);
            req = payouts.save(req);
            backdate("payout_requests", req.getId(), "created_at", now.minus(sp.daysAgo(), ChronoUnit.DAYS));
        }
    }

    private void seedSupportTickets(List<UserAccount> customers, Instant now) {
        if (supportTickets.count() > 0 || customers.isEmpty()) return;
        SupportCategory cat = supportCategories.findAll().stream().findFirst()
                .orElseGet(() -> supportCategories.save(
                        new SupportCategory("Booking Help", "booking-help", "Questions about bookings and schedules.", 1, true)));
        SupportPriority normal = supportPriorities.findAll().stream().findFirst()
                .orElseGet(() -> supportPriorities.save(
                        new SupportPriority("Normal", "NORMAL", 1, 240, true)));

        record TicketSpec(String subject, String desc, SupportTicketStatus status, int daysAgo) {}
        List<TicketSpec> specs = List.of(
                new TicketSpec("Need to reschedule tomorrow's AC visit", "Please move my slot from 11 AM to 4 PM.", SupportTicketStatus.OPEN, 1),
                new TicketSpec("Invoice copy requested", "Need a PDF copy of last month's cleaning invoice.", SupportTicketStatus.IN_PROGRESS, 4),
                new TicketSpec("Question about warranty coverage", "Does the 30-day warranty cover gas check follow-ups?", SupportTicketStatus.RESOLVED, 9),
                new TicketSpec("Payment confirmation delayed", "Paid via bKash, waiting for status sync.", SupportTicketStatus.ESCALATED, 2),
                new TicketSpec("How to add a second home address", "Cannot find the save button for office address.", SupportTicketStatus.CLOSED, 15)
        );
        for (int i = 0; i < specs.size(); i++) {
            TicketSpec sp = specs.get(i);
            UserAccount customer = customers.get(i % customers.size());
            SupportTicket ticket = supportTickets.save(new SupportTicket(
                    String.format("TKT-DEMO-%03d", 401 + i),
                    customer.getId(), cat.getId(), normal.getId(), sp.subject(), sp.desc()));
            if (sp.status() == SupportTicketStatus.ESCALATED) {
                ticket.escalate("Payment reconciliation requested.");
            } else {
                ticket.changeStatus(sp.status());
            }
            supportTickets.save(ticket);
            backdate("support_tickets", ticket.getId(), "created_at", now.minus(sp.daysAgo(), ChronoUnit.DAYS));
        }
    }

    private void seedPromotions(UUID actorId) {
        if (promotions.count() > 0) return;
        promotions.save(new Promotion(
                "BASH20", "on your first booking!",
                "Valid on electrical, plumbing, AC & cleaning services.",
                DiscountType.PERCENTAGE, new BigDecimal("20"),
                new BigDecimal("500"), new BigDecimal("500"),
                500, LocalDate.now().minusDays(5), LocalDate.now().plusMonths(3),
                Set.of(), Set.of(), true, actorId));
        promotions.save(new Promotion(
                "CLEAN300", "Flat ৳300 off deep cleaning",
                "Book any full home cleaning package above ৳2,000.",
                DiscountType.FIXED_AMOUNT, new BigDecimal("300"),
                new BigDecimal("2000"), null,
                200, LocalDate.now().minusDays(2), LocalDate.now().plusMonths(2),
                Set.of(), Set.of(), true, actorId));
    }

    private UserAccount upsertUser(String fullName, String email, String encodedPass,
                                   Role role, AccountStatus status, Instant createdAt) {
        return users.findByEmailIgnoreCase(email).orElseGet(() -> {
            UserAccount u = new UserAccount(fullName, email, null, encodedPass, role);
            u.setStatus(status);
            u.setEmailVerified(status == AccountStatus.ACTIVE);
            u = users.save(u);
            backdate("users", u.getId(), "created_at", createdAt);
            backdate("users", u.getId(), "updated_at", createdAt);
            return u;
        });
    }

    private void backdate(String collection, UUID id, String field, Instant value) {
        mongo.updateFirst(Query.query(Criteria.where("_id").is(id)), Update.update(field, value), collection);
    }

    private LocationNode findDivision(List<LocationNode> divisions, String match) {
        return divisions.stream()
                .filter(d -> d.getName().toLowerCase(Locale.ROOT).contains(match))
                .findFirst()
                .orElse(null);
    }

    private void evictCaches() {
        for (String name : List.of(
                "admin-overview", "admin-service-list", "public-homepage-meta",
                "public-service-catalog", "public-featured-providers", "public-provider-search")) {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                try {
                    cache.clear();
                } catch (RuntimeException ex) {
                    log.debug("Could not evict demo-seed cache {}: {}", name, ex.getMessage());
                }
            }
        }
    }
}
