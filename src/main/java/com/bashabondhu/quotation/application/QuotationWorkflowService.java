package com.bashabondhu.quotation.application;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.domain.BookingStatusHistory;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.booking.persistence.BookingStatusHistoryRepository;
import com.bashabondhu.catalog.domain.PricingMethod;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.quotation.api.QuotationAdminDtos.CustomerDecision;
import com.bashabondhu.quotation.api.QuotationAdminDtos.DraftRequest;
import com.bashabondhu.quotation.api.QuotationAdminDtos.DraftEditRequest;
import com.bashabondhu.quotation.api.QuotationAdminDtos.ParticipantView;
import com.bashabondhu.quotation.domain.Quotation;
import com.bashabondhu.quotation.domain.QuotationStatus;
import com.bashabondhu.quotation.domain.QuotationStatusHistory;
import com.bashabondhu.quotation.persistence.QuotationPolicyRepository;
import com.bashabondhu.quotation.persistence.QuotationRepository;
import com.bashabondhu.quotation.persistence.QuotationStatusHistoryRepository;
import com.bashabondhu.servicearea.persistence.ProviderAreaAvailabilityRepository;
import com.bashabondhu.provider.application.ProviderBookingAvailabilityService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuotationWorkflowService {
    private static final Set<QuotationStatus> OPEN_PROVIDER_QUOTES = Set.of(QuotationStatus.DRAFT, QuotationStatus.SUBMITTED, QuotationStatus.SENT);
    private static final UUID SYSTEM_ACTOR = new UUID(0, 0);
    private final QuotationRepository quotations;
    private final QuotationStatusHistoryRepository quotationHistory;
    private final QuotationPolicyRepository policies;
    private final BookingRepository bookings;
    private final BookingStatusHistoryRepository bookingHistory;
    private final ServiceOfferingRepository services;
    private final ProviderAreaAvailabilityRepository providerAreas;
    private final UserAccountRepository users;
    private final ProviderBookingAvailabilityService availability;

    public QuotationWorkflowService(QuotationRepository quotations, QuotationStatusHistoryRepository quotationHistory,
            QuotationPolicyRepository policies, BookingRepository bookings, BookingStatusHistoryRepository bookingHistory,
            ServiceOfferingRepository services, ProviderAreaAvailabilityRepository providerAreas,
            UserAccountRepository users, ProviderBookingAvailabilityService availability) {
        this.quotations = quotations; this.quotationHistory = quotationHistory; this.policies = policies;
        this.bookings = bookings; this.bookingHistory = bookingHistory; this.services = services;
        this.providerAreas = providerAreas; this.users = users;
        this.availability = availability;
    }

    @Scheduled(fixedDelayString = "${app.quotation.expiry-scan-delay:60000}")
    @Transactional
    public void expireSubmittedQuotes() {
        for (Quotation quotation : quotations.findAllByStatusInAndValidUntilBefore(
                Set.of(QuotationStatus.SUBMITTED, QuotationStatus.SENT), Instant.now())) {
            QuotationStatus previous = quotation.getStatus() == QuotationStatus.SENT
                    ? QuotationStatus.SUBMITTED : quotation.getStatus();
            quotation.changeStatus(QuotationStatus.EXPIRED);
            quotations.save(quotation);
            quotationHistory.save(new QuotationStatusHistory(quotation.getId(), previous, QuotationStatus.EXPIRED,
                    "Quotation validity elapsed.", SYSTEM_ACTOR));
        }
    }

    @Transactional
    public ParticipantView createDraft(UUID providerId, DraftRequest request) {
        var provider = requireRole(providerId, Role.PROVIDER);
        Booking booking = bookings.findByIdForUpdate(request.bookingId()).orElseThrow(() -> new NotFoundException("Booking not found."));
        if (booking.getStatus() != BookingStatus.PENDING || booking.getProviderId() != null)
            throw new ConflictException("This booking is no longer open for provider quotations.");
        var service = services.findByIdAndActiveTrue(booking.getServiceId())
                .orElseThrow(() -> new NotFoundException("Active service not found."));
        if (service.getPricingMethod() != PricingMethod.QUOTATION_REQUIRED
                && service.getPricingMethod() != PricingMethod.INSPECTION_REQUIRED)
            throw new ConflictException("This service does not accept provider quotations.");
        if (providerAreas.findByProviderIdAndLocationId(providerId, booking.getLocationId())
                .filter(area -> area.isAvailable()).isEmpty())
            throw new ConflictException("You are not available in this booking location.");
        availability.requireAvailable(providerId, booking);
        if (quotations.existsByBookingIdAndProviderIdAndStatusIn(booking.getId(), providerId, OPEN_PROVIDER_QUOTES))
            throw new ConflictException("You already have an open quotation for this booking.");

        BigDecimal labor = money(request.laborCost()), material = money(request.materialCost()), extra = money(request.additionalCharges());
        if (labor.add(material).add(extra).compareTo(new BigDecimal("9999999999.99")) > 0)
            throw new ConflictException("The quotation total exceeds the supported amount.");
        Quotation saved = quotations.save(new Quotation(reference(), booking.getId(), booking.getCustomerId(), providerId,
                booking.getServiceId(), booking.getLocationId(), labor, material, extra, request.workDescription().trim(),
                request.estimatedDurationMinutes(), request.termsAndConditions().trim()));
        quotationHistory.save(new QuotationStatusHistory(saved.getId(), null, QuotationStatus.DRAFT,
                "Provider created quotation draft.", providerId));
        return participantView(saved);
    }

    @Transactional
    public ParticipantView submit(UUID providerId, UUID quotationId, Integer requestedValidityDays) {
        requireRole(providerId, Role.PROVIDER);
        Quotation quotation = quotations.findByIdForUpdate(quotationId).orElseThrow(() -> new NotFoundException("Quotation not found."));
        if (!quotation.getProviderId().equals(providerId)) throw new NotFoundException("Quotation not found.");
        if (quotation.getStatus() != QuotationStatus.DRAFT)
            throw new ConflictException("Only a draft quotation can be submitted.");
        Booking booking = bookings.findByIdForUpdate(quotation.getBookingId()).orElseThrow(() -> new NotFoundException("Booking not found."));
        if (booking.getStatus() != BookingStatus.PENDING || booking.getProviderId() != null)
            throw new ConflictException("This booking is no longer open for a quotation.");
        int maximumValidityDays = policies.findById(1).map(p -> p.getValidityDays()).orElse(7);
        int validityDays = requestedValidityDays == null ? maximumValidityDays : requestedValidityDays;
        if (validityDays < 1 || validityDays > maximumValidityDays)
            throw new ConflictException("Quotation validity must be between 1 and " + maximumValidityDays + " days.");
        quotation.submit(Instant.now().plusSeconds(validityDays * 86400L));
        quotation = quotations.save(quotation);
        quotationHistory.save(new QuotationStatusHistory(quotationId, QuotationStatus.DRAFT, QuotationStatus.SUBMITTED,
                "Provider submitted quotation.", providerId));
        return participantView(quotation);
    }

    @Transactional
    public ParticipantView editDraft(UUID providerId, UUID quotationId, DraftEditRequest request) {
        requireRole(providerId, Role.PROVIDER);
        Quotation quotation = quotations.findByIdForUpdate(quotationId)
                .orElseThrow(() -> new NotFoundException("Quotation not found."));
        if (!quotation.getProviderId().equals(providerId)) throw new NotFoundException("Quotation not found.");
        if (quotation.getStatus() != QuotationStatus.DRAFT)
            throw new ConflictException("Only an unsent draft can be edited. Submitted quotation history is preserved.");
        BigDecimal labor = money(request.laborCost());
        BigDecimal material = money(request.materialCost());
        BigDecimal additional = money(request.additionalCharges());
        if (labor.add(material).add(additional).compareTo(new BigDecimal("9999999999.99")) > 0)
            throw new ConflictException("The quotation total exceeds the supported amount.");
        quotation.editDraft(labor, material, additional, request.workDescription().trim(),
                request.estimatedDurationMinutes(), request.termsAndConditions().trim());
        quotation = quotations.save(quotation);
        quotationHistory.save(new QuotationStatusHistory(quotationId, QuotationStatus.DRAFT, QuotationStatus.DRAFT,
                "Provider edited quotation draft.", providerId));
        return participantView(quotation);
    }

    @Transactional(readOnly = true)
    public List<ParticipantView> providerQuotes(UUID providerId) {
        requireRole(providerId, Role.PROVIDER);
        return quotations.findAllByProviderIdOrderByCreatedAtDesc(providerId).stream().map(this::participantView).toList();
    }

    @Transactional(readOnly = true)
    public List<ParticipantView> compareForCustomer(UUID customerId, UUID bookingId) {
        requireRole(customerId, Role.CUSTOMER);
        Booking booking = bookings.findById(bookingId).filter(value -> value.getCustomerId().equals(customerId))
                .orElseThrow(() -> new NotFoundException("Booking not found."));
        return quotations.findAllByBookingIdOrderByCreatedAtAsc(bookingId).stream()
                .filter(q -> q.getStatus() != QuotationStatus.DRAFT)
                .map(this::participantView).toList();
    }

    @Transactional
    public ParticipantView decide(UUID customerId, UUID quotationId, CustomerDecision request) {
        requireRole(customerId, Role.CUSTOMER);
        if (request.status() != QuotationStatus.ACCEPTED && request.status() != QuotationStatus.REJECTED)
            throw new ConflictException("Customer can accept or reject a submitted quotation.");
        Quotation quotation = quotations.findByIdForUpdate(quotationId).orElseThrow(() -> new NotFoundException("Quotation not found."));
        if (!quotation.getCustomerId().equals(customerId)) throw new NotFoundException("Quotation not found.");
        if (quotation.getStatus() != QuotationStatus.SUBMITTED && quotation.getStatus() != QuotationStatus.SENT)
            throw new ConflictException("Only a submitted, undecided quotation can be reviewed.");
        if (quotation.getValidUntil().isBefore(Instant.now())) {
            quotation.changeStatus(QuotationStatus.EXPIRED);
            quotation = quotations.save(quotation);
            quotationHistory.save(new QuotationStatusHistory(quotationId, QuotationStatus.SUBMITTED,
                    QuotationStatus.EXPIRED, "Quotation validity elapsed.", customerId));
            return participantView(quotation);
        }
        if (request.status() == QuotationStatus.REJECTED && (request.reason() == null || request.reason().isBlank()))
            throw new ConflictException("A reason is required when rejecting a quotation.");
        Booking booking = bookings.findByIdForUpdate(quotation.getBookingId()).orElseThrow(() -> new NotFoundException("Booking not found."));
        if (booking.getStatus() != BookingStatus.PENDING || booking.getProviderId() != null)
            throw new ConflictException("This booking already has a provider or is no longer pending.");

        quotation.changeStatus(request.status());
        quotation = quotations.save(quotation);
        quotationHistory.save(new QuotationStatusHistory(quotationId, QuotationStatus.SUBMITTED, request.status(),
                request.reason() == null || request.reason().isBlank() ? "Customer accepted the quotation." : request.reason().trim(), customerId));
        if (request.status() == QuotationStatus.ACCEPTED) {
            availability.requireAvailable(quotation.getProviderId(), booking);
            booking.acceptQuotation(quotation.getProviderId(), quotation.getAmount());
            bookings.save(booking);
            bookingHistory.save(new BookingStatusHistory(booking.getId(), BookingStatus.PENDING,
                    BookingStatus.PROVIDER_ASSIGNED, "Customer accepted quotation " + quotation.getReference() + ".",
                    customerId, Role.CUSTOMER.name()));
            for (Quotation other : quotations.findAllByBookingIdOrderByCreatedAtAsc(booking.getId())) {
                if (!other.getId().equals(quotationId) && other.getStatus() == QuotationStatus.SUBMITTED) {
                    other.changeStatus(QuotationStatus.REJECTED);
                    quotations.save(other);
                    quotationHistory.save(new QuotationStatusHistory(other.getId(), QuotationStatus.SUBMITTED,
                            QuotationStatus.REJECTED, "Another quotation was accepted for this booking.", customerId));
                }
            }
        }
        return participantView(quotation);
    }

    private com.bashabondhu.auth.domain.UserAccount requireRole(UUID id, Role role) {
        return users.findById(id).filter(user -> user.getStatus() == AccountStatus.ACTIVE && user.getRole() == role)
                .orElseThrow(() -> new NotFoundException("Active account not found."));
    }
    private ParticipantView participantView(Quotation q) {
        String bookingReference = q.getBookingId() == null ? null : bookings.findById(q.getBookingId()).map(Booking::getBookingReference).orElse(null);
        var provider = users.findById(q.getProviderId()).orElse(null);
        return new ParticipantView(q.getId(), q.getReference(), q.getBookingId(), bookingReference, q.getProviderId(),
                provider == null ? null : provider.getFullName(), q.getLaborCost(), q.getMaterialCost(), q.getAdditionalCharges(),
                q.getAmount(), q.getWorkDescription(), q.getEstimatedDurationMinutes(), q.getTermsAndConditions(),
                effectiveStatus(q), q.getValidUntil(), q.getSubmittedAt());
    }
    private QuotationStatus effectiveStatus(Quotation quotation) {
        if ((quotation.getStatus() == QuotationStatus.SUBMITTED || quotation.getStatus() == QuotationStatus.SENT)
                && quotation.getValidUntil() != null && quotation.getValidUntil().isBefore(Instant.now())) return QuotationStatus.EXPIRED;
        return quotation.getStatus() == QuotationStatus.SENT ? QuotationStatus.SUBMITTED
                : quotation.getStatus() == QuotationStatus.DECLINED ? QuotationStatus.REJECTED : quotation.getStatus();
    }
    private BigDecimal money(BigDecimal value) { return value.setScale(2, java.math.RoundingMode.HALF_UP); }
    private String reference() { return "QT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 14).toUpperCase(); }
}
