package com.bashabondhu.booking.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.api.ProviderJobUpdateDecisionRequest;
import com.bashabondhu.booking.api.ProviderJobUpdateRequest;
import com.bashabondhu.booking.api.ProviderJobUpdateView;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.domain.ProviderJobUpdate;
import com.bashabondhu.booking.domain.ProviderJobUpdateStatus;
import com.bashabondhu.booking.domain.ProviderJobUpdateType;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.booking.persistence.ProviderJobUpdateRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProviderJobUpdateService {
    private final BookingRepository bookings;
    private final ProviderJobUpdateRepository updates;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;

    public ProviderJobUpdateService(BookingRepository bookings, ProviderJobUpdateRepository updates,
            UserAccountRepository users, AdminAuditRepository audits) {
        this.bookings = bookings;
        this.updates = updates;
        this.users = users;
        this.audits = audits;
    }

    @Transactional(readOnly = true)
    public List<ProviderJobUpdateView> list(UUID actorId, UUID bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking not found."));
        var actor = users.findById(actorId).filter(user -> user.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("Account not found."));
        if (actor.getRole() != Role.ADMIN && !actorId.equals(booking.getCustomerId()) && !actorId.equals(booking.getProviderId()))
            throw new NotFoundException("Booking not found.");
        return updates.findByBookingIdOrderByCreatedAtAsc(bookingId).stream().map(this::view).toList();
    }

    @Transactional
    public ProviderJobUpdateView create(UUID providerId, UUID bookingId, ProviderJobUpdateRequest request, String remote) {
        requireActiveRole(providerId, Role.PROVIDER);
        Booking booking = bookings.findByIdForUpdate(bookingId).filter(item -> providerId.equals(item.getProviderId()))
                .orElseThrow(() -> new NotFoundException("Booking not found."));
        if (request.type() == ProviderJobUpdateType.EXTRA_WORK_REQUEST) {
            if (booking.getStatus() != BookingStatus.ARRIVED && booking.getStatus() != BookingStatus.IN_PROGRESS)
                throw new ConflictException("Extra work can only be requested during an active service visit.");
            if (request.proposedAmount() == null || request.proposedAmount().compareTo(BigDecimal.ZERO) < 0
                    || request.proposedAmount().compareTo(new BigDecimal("9999999999.99")) > 0)
                throw new ConflictException("Enter a valid proposed amount for the extra work.");
        } else {
            if (request.proposedAmount() != null)
                throw new ConflictException("A work note cannot change the agreed booking price.");
            if (booking.getStatus() != BookingStatus.ARRIVED && booking.getStatus() != BookingStatus.IN_PROGRESS)
                throw new ConflictException("Work notes can only be added during an active service visit.");
        }
        ProviderJobUpdateStatus status = request.type() == ProviderJobUpdateType.EXTRA_WORK_REQUEST
                ? ProviderJobUpdateStatus.PENDING_CUSTOMER_APPROVAL : ProviderJobUpdateStatus.RECORDED;
        ProviderJobUpdate saved = updates.save(new ProviderJobUpdate(bookingId, providerId, request.type(), status,
                request.description().trim(), request.proposedAmount()));
        audits.save(new AdminAuditRecord(providerId, "PROVIDER_JOB_UPDATE_CREATED", "PROVIDER_JOB_UPDATE",
                saved.getId().toString(), null, request.type().name() + "; status=" + status.name(), remote));
        return view(saved);
    }

    @Transactional
    public ProviderJobUpdateView decide(UUID customerId, UUID bookingId, UUID updateId,
            ProviderJobUpdateDecisionRequest request, String remote) {
        requireActiveRole(customerId, Role.CUSTOMER);
        Booking booking = bookings.findByIdForUpdate(bookingId).filter(item -> customerId.equals(item.getCustomerId()))
                .orElseThrow(() -> new NotFoundException("Booking not found."));
        if (booking.getStatus() != BookingStatus.ARRIVED && booking.getStatus() != BookingStatus.IN_PROGRESS)
            throw new ConflictException("Extra work can only be approved during an active service visit.");
        ProviderJobUpdate update = updates.findByIdAndBookingId(updateId, bookingId)
                .orElseThrow(() -> new NotFoundException("Job update not found."));
        if (update.getType() != ProviderJobUpdateType.EXTRA_WORK_REQUEST
                || update.getStatus() != ProviderJobUpdateStatus.PENDING_CUSTOMER_APPROVAL)
            throw new ConflictException("This extra-work request is no longer awaiting a decision.");
        if (!request.approved() && (request.reason() == null || request.reason().isBlank()))
            throw new ConflictException("Add a reason when declining extra work.");
        update.decide(customerId, request.approved(), request.reason() == null ? null : request.reason().trim());
        update = updates.save(update);
        audits.save(new AdminAuditRecord(customerId, "EXTRA_WORK_" + (request.approved() ? "APPROVED" : "REJECTED"),
                "PROVIDER_JOB_UPDATE", updateId.toString(), ProviderJobUpdateStatus.PENDING_CUSTOMER_APPROVAL.name(),
                update.getStatus().name(), remote));
        // Approval records consent only; it does not settle or mutate the booking payment.
        return view(update);
    }

    private void requireActiveRole(UUID userId, Role role) {
        users.findById(userId).filter(user -> user.getStatus() == AccountStatus.ACTIVE && user.getRole() == role)
                .orElseThrow(() -> new NotFoundException("Active account not found."));
    }

    private ProviderJobUpdateView view(ProviderJobUpdate item) {
        return new ProviderJobUpdateView(item.getId(), item.getBookingId(), item.getProviderId(), item.getType(),
                item.getStatus(), item.getDescription(), item.getProposedAmount(), item.getDecisionReason(),
                item.getCreatedAt(), item.getDecidedAt());
    }
}
