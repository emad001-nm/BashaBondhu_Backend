package com.bashabondhu.refund.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.payment.domain.PaymentStatus;
import com.bashabondhu.payment.domain.PaymentStatusHistory;
import com.bashabondhu.payment.domain.PaymentTransaction;
import com.bashabondhu.payment.persistence.PaymentStatusHistoryRepository;
import com.bashabondhu.payment.persistence.PaymentTransactionRepository;
import com.bashabondhu.provider.application.CloudinaryPrivateStorage;
import com.bashabondhu.refund.api.RefundAdminDtos.*;
import com.bashabondhu.refund.domain.RefundEvidence;
import com.bashabondhu.refund.domain.RefundHistory;
import com.bashabondhu.refund.domain.RefundRequest;
import com.bashabondhu.refund.domain.RefundReviewNote;
import com.bashabondhu.refund.domain.RefundStatus;
import com.bashabondhu.refund.persistence.RefundEvidenceRepository;
import com.bashabondhu.refund.persistence.RefundHistoryRepository;
import com.bashabondhu.refund.persistence.RefundRequestRepository;
import com.bashabondhu.refund.persistence.RefundReviewNoteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class RefundAdminService {
    private final RefundRequestRepository refunds;
    private final RefundEvidenceRepository evidence;
    private final RefundHistoryRepository history;
    private final RefundReviewNoteRepository notes;
    private final PaymentTransactionRepository payments;
    private final PaymentStatusHistoryRepository paymentHistory;
    private final BookingRepository bookings;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final CloudinaryPrivateStorage storage;

    public RefundAdminService(RefundRequestRepository refunds,
                              RefundEvidenceRepository evidence,
                              RefundHistoryRepository history,
                              RefundReviewNoteRepository notes,
                              PaymentTransactionRepository payments,
                              PaymentStatusHistoryRepository paymentHistory,
                              BookingRepository bookings,
                              UserAccountRepository users,
                              AdminAuditRepository audits,
                              CloudinaryPrivateStorage storage) {
        this.refunds = refunds;
        this.evidence = evidence;
        this.history = history;
        this.notes = notes;
        this.payments = payments;
        this.paymentHistory = paymentHistory;
        this.bookings = bookings;
        this.users = users;
        this.audits = audits;
        this.storage = storage;
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        return new Summary(
                refunds.count(),
                refunds.countByStatus(RefundStatus.REQUESTED),
                refunds.countByStatus(RefundStatus.UNDER_REVIEW),
                refunds.countByStatus(RefundStatus.APPROVED),
                refunds.countByStatus(RefundStatus.REJECTED),
                refunds.countByStatus(RefundStatus.PROCESSING),
                refunds.countByStatus(RefundStatus.COMPLETED),
                refunds.countByStatus(RefundStatus.FAILED));
    }

    @Transactional(readOnly = true)
    public Page<View> list(String query, RefundStatus status, Pageable pageable) {
        String q = query == null ? "" : query.trim();
        Set<UUID> userIds = matchingUsers(q);
        Page<RefundRequest> page = refunds.search(q, userIds, status, pageable);
        List<RefundRequest> rows = page.getContent();
        Set<UUID> paymentIds = new HashSet<>(), bookingIds = new HashSet<>(), userLookupIds = new HashSet<>(), refundIds = new HashSet<>();
        for (RefundRequest row : rows) {
            if (row.getPaymentId() != null) paymentIds.add(row.getPaymentId());
            if (row.getBookingId() != null) bookingIds.add(row.getBookingId());
            if (row.getRequestedBy() != null) userLookupIds.add(row.getRequestedBy());
            if (row.getProviderId() != null) userLookupIds.add(row.getProviderId());
            refundIds.add(row.getId());
        }
        Map<UUID, PaymentTransaction> paymentMap = payments.findAllById(paymentIds).stream()
                .collect(java.util.stream.Collectors.toMap(PaymentTransaction::getId, p -> p));
        Map<UUID, Booking> bookingMap = bookings.findAllById(bookingIds).stream()
                .collect(java.util.stream.Collectors.toMap(Booking::getId, b -> b));
        Map<UUID, UserAccount> userMap = users.findAllById(userLookupIds).stream()
                .collect(java.util.stream.Collectors.toMap(UserAccount::getId, u -> u));
        Map<UUID, Long> evidenceCounts = evidence.findByRefundIdIn(refundIds).stream()
                .collect(java.util.stream.Collectors.groupingBy(RefundEvidence::getRefundId, java.util.stream.Collectors.counting()));
        List<View> result = rows.stream().map(row -> view(row, paymentMap.get(row.getPaymentId()),
                bookingMap.get(row.getBookingId()), userMap.get(row.getRequestedBy()), userMap.get(row.getProviderId()),
                evidenceCounts.getOrDefault(row.getId(), 0L))).toList();
        return new org.springframework.data.domain.PageImpl<>(result, pageable, page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public View detail(UUID id) { return view(require(id)); }

    @Transactional
    public List<Evidence> evidenceList(UUID actor, UUID id, String remote) {
        require(id);
        List<RefundEvidence> docs = evidence.findByRefundIdOrderByUploadedAtDesc(id);
        docs.forEach(doc -> audits.save(new AdminAuditRecord(actor, "REFUND_EVIDENCE_METADATA_ACCESSED",
                "REFUND_EVIDENCE", doc.getId().toString(), null, doc.getContentType(), remote)));
        return docs.stream().map(this::evidenceView).toList();
    }

    @Transactional(noRollbackFor = RuntimeException.class)
    public EvidencePreview previewEvidence(UUID actor, UUID evidenceId, String remote) {
        RefundEvidence doc = evidence.findById(evidenceId)
                .orElseThrow(() -> new NotFoundException("Refund evidence not found."));
        audits.save(new AdminAuditRecord(actor, "REFUND_EVIDENCE_ACCESSED",
                "REFUND_EVIDENCE", evidenceId.toString(), null, doc.getContentType(), remote));
        return new EvidencePreview(storage.download(doc.getStorageKey()), doc.getContentType(), doc.getOriginalFilename());
    }

    @Transactional(readOnly = true)
    public List<History> history(UUID id) {
        require(id);
        return history.findByRefundIdOrderByOccurredAtDesc(id).stream()
                .map(h -> new History(h.getId(), h.getPreviousStatus(), h.getNewStatus(),
                        h.getReason(), h.getExecutionReference(), h.getChangedBy(), h.getOccurredAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Note> notes(UUID id) {
        require(id);
        return notes.findByRefundIdOrderByCreatedAtDesc(id).stream()
                .map(n -> new Note(n.getId(), n.getNoteType(), n.getNote(), n.getCreatedBy(), n.getCreatedAt()))
                .toList();
    }

    @Transactional
    public Note addNote(UUID actor, UUID id, ReviewNote request, String remote) {
        RefundRequest refund = require(id);
        String text = request.note().trim();
        RefundReviewNote note = notes.save(new RefundReviewNote(id, request.type(), text, actor));
        audits.save(new AdminAuditRecord(actor, "REFUND_REVIEW_NOTE_ADDED", "REFUND",
                refund.getRefundReference(), null, request.type() + "; " + text, remote));
        return new Note(note.getId(), note.getNoteType(), note.getNote(), note.getCreatedBy(), note.getCreatedAt());
    }

    @Transactional
    public View decide(UUID actor, UUID id, Decision request, String remote) {
        RefundRequest refund = require(id);
        RefundStatus previous = refund.getStatus(), next = request.status();
        boolean allowed = (previous == RefundStatus.REQUESTED
                && (next == RefundStatus.UNDER_REVIEW || next == RefundStatus.REJECTED))
                || (previous == RefundStatus.UNDER_REVIEW && (next == RefundStatus.APPROVED || next == RefundStatus.REJECTED))
                || (previous == RefundStatus.APPROVED && next == RefundStatus.PROCESSING)
                || (previous == RefundStatus.PROCESSING && (next == RefundStatus.COMPLETED || next == RefundStatus.FAILED));
        if (!allowed) throw new ConflictException("This refund status change is not allowed.");
        if ((next == RefundStatus.PROCESSING || next == RefundStatus.COMPLETED || next == RefundStatus.FAILED)
                && (request.executionReference() == null || request.executionReference().isBlank()))
            throw new IllegalArgumentException("An execution or gateway reference is required for this refund action.");
        String reference = request.executionReference() == null ? null : request.executionReference().trim();
        String reason = request.reason().trim();
        refund.transition(next, reference);
        refund = refunds.save(refund);
        syncPaymentStatus(refund, next, actor, reason);
        history.save(new RefundHistory(id, previous, next, reason, reference, actor));
        audits.save(new AdminAuditRecord(actor, "REFUND_STATUS_CHANGED", "REFUND",
                refund.getRefundReference(), previous.name(),
                next.name() + "; reason=" + reason + (reference == null ? "" : "; execution=" + reference), remote));
        return view(refund);
    }

    private void syncPaymentStatus(RefundRequest refund, RefundStatus refundStatus, UUID actor, String reason) {
        PaymentTransaction payment = payments.findById(refund.getPaymentId()).orElse(null);
        if (payment == null) return;
        PaymentStatus previous = payment.getStatus(), next = null;
        if (refundStatus == RefundStatus.PROCESSING) {
            next = PaymentStatus.REFUND_PENDING;
        } else if (refundStatus == RefundStatus.COMPLETED) {
            BigDecimal completed = refunds.findAllByPaymentIdOrderByCreatedAtAsc(refund.getPaymentId()).stream()
                    .filter(r -> r.getStatus() == RefundStatus.COMPLETED)
                    .map(RefundRequest::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            next = completed.compareTo(payment.getAmount()) >= 0
                    ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED;
        } else if (refundStatus == RefundStatus.FAILED) {
            BigDecimal completed = refunds.findAllByPaymentIdOrderByCreatedAtAsc(refund.getPaymentId()).stream()
                    .filter(r -> r.getStatus() == RefundStatus.COMPLETED)
                    .map(RefundRequest::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            next = completed.signum() > 0 ? PaymentStatus.PARTIALLY_REFUNDED : PaymentStatus.PAID;
        }
        if (next != null && previous != next) {
            payment.transition(next, null, null);
            payments.save(payment);
            paymentHistory.save(new PaymentStatusHistory(payment.getId(), previous, next,
                    "Refund " + refund.getRefundReference() + " moved to " + refundStatus + ": " + reason, actor));
        }
    }

    private Set<UUID> matchingUsers(String query) { return users.findMatchingIds(null, query, 500); }
    private RefundRequest require(UUID id) {
        return refunds.findById(id).orElseThrow(() -> new NotFoundException("Refund request not found."));
    }
    private View view(RefundRequest refund) {
        PaymentTransaction payment = payments.findById(refund.getPaymentId()).orElse(null);
        Booking booking = refund.getBookingId() == null ? null : bookings.findById(refund.getBookingId()).orElse(null);
        UserAccount customer = users.findById(refund.getRequestedBy()).orElse(null);
        UserAccount provider = refund.getProviderId() == null ? null : users.findById(refund.getProviderId()).orElse(null);
        return view(refund, payment, booking, customer, provider,
                evidence.findByRefundIdOrderByUploadedAtDesc(refund.getId()).size());
    }
    private View view(RefundRequest refund, PaymentTransaction payment, Booking booking,
                      UserAccount customer, UserAccount provider, long evidenceCount) {
        return new View(refund.getId(), refund.getRefundReference(), refund.getPaymentId(),
                payment == null ? null : payment.getTransactionId(),
                payment == null ? null : payment.getGatewayReference(),
                refund.getBookingId(), booking == null ? null : booking.getBookingReference(),
                refund.getRequestedBy(), customer == null ? null : customer.getFullName(),
                customer == null ? null : customer.getEmail(),
                refund.getProviderId(), provider == null ? null : provider.getFullName(),
                refund.getAmount(), refund.getCurrency(), refund.getRequestReason(),
                refund.getDisputeReference(), refund.getDisputeResolutionSummary(),
                refund.getStatus(), refund.getExecutionReference(),
                evidenceCount,
                refund.getCreatedAt(), refund.getUpdatedAt());
    }
    private Evidence evidenceView(RefundEvidence item) {
        return new Evidence(item.getId(), item.getOriginalFilename(), item.getContentType(),
                item.getUploadedBy(), item.getUploadedAt());
    }
    public record EvidencePreview(byte[] content, String contentType, String filename) {}
}
