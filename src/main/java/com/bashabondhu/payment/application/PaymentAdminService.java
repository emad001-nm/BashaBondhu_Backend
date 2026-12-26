package com.bashabondhu.payment.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.payment.api.PaymentAdminDtos.*;
import com.bashabondhu.payment.domain.*;
import com.bashabondhu.payment.persistence.*;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentAdminService {
    private final PaymentTransactionRepository payments;
    private final PaymentCallbackReceiptRepository callbacks;
    private final PaymentReconciliationRepository reconciliations;
    private final PaymentStatusHistoryRepository statusHistory;
    private final UserAccountRepository users;
    private final BookingRepository bookings;
    private final AdminAuditRepository audits;

    public PaymentAdminService(PaymentTransactionRepository payments, PaymentCallbackReceiptRepository callbacks,
            PaymentReconciliationRepository reconciliations, PaymentStatusHistoryRepository statusHistory,
            UserAccountRepository users, BookingRepository bookings, AdminAuditRepository audits) {
        this.payments = payments; this.callbacks = callbacks; this.reconciliations = reconciliations;
        this.statusHistory = statusHistory; this.users = users; this.bookings = bookings; this.audits = audits;
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        return new Summary(payments.count(), payments.countUnpaidBookings(), payments.countByStatus(PaymentStatus.PENDING),
                payments.countByStatus(PaymentStatus.PAID) + payments.countByStatus(PaymentStatus.SUCCEEDED),
                payments.countByStatus(PaymentStatus.FAILED), payments.countByStatus(PaymentStatus.REFUND_PENDING),
                payments.countByStatus(PaymentStatus.PARTIALLY_REFUNDED), payments.countByStatus(PaymentStatus.REFUNDED),
                callbacks.countByDuplicateDeliveryTrue(), payments.countAwaitingReconciliation());
    }

    @Transactional(readOnly = true)
    public Page<View> list(String query, PaymentStatus status, boolean failedOnly, boolean awaitingReconciliation, Pageable pageable) {
        String term = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        Specification<PaymentTransaction> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!term.isBlank()) predicates.add(cb.or(cb.like(cb.lower(root.get("transactionId")), "%" + term + "%"),
                    cb.like(cb.lower(root.get("gatewayReference")), "%" + term + "%")));
            if (status == PaymentStatus.PAID) predicates.add(root.get("status").in(PaymentStatus.PAID, PaymentStatus.SUCCEEDED));
            else if (status != null && status != PaymentStatus.UNPAID) predicates.add(cb.equal(root.get("status"), status));
            if (failedOnly) predicates.add(cb.equal(root.get("status"), PaymentStatus.FAILED));
            if (awaitingReconciliation) {
                var sub = cq.subquery(UUID.class); var reconciled = sub.from(PaymentReconciliation.class);
                sub.select(reconciled.get("paymentId")).where(cb.equal(reconciled.get("paymentId"), root.get("id")));
                predicates.add(cb.and(root.get("status").in(PaymentStatus.PENDING, PaymentStatus.FAILED), cb.not(cb.exists(sub))));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return payments.findAll(spec, pageable).map(this::view);
    }

    @Transactional(readOnly = true) public View detail(UUID id) { return view(require(id)); }
    @Transactional(readOnly = true) public List<Callback> callbackHistory(UUID id) {
        require(id); return callbacks.findByPaymentIdOrderByReceivedAtDesc(id).stream()
                .map(c -> new Callback(c.getId(), c.getGateway(), c.getEventReference(), c.isDuplicateDelivery(), c.getReceivedAt())).toList();
    }
    @Transactional(readOnly = true) public List<Reconciliation> reconciliationHistory(UUID id) {
        require(id); return reconciliations.findByPaymentIdOrderByReconciledAtDesc(id).stream().map(this::reconciliationView).toList();
    }
    @Transactional(readOnly = true) public List<StatusHistory> statusHistory(UUID id) {
        require(id); return statusHistory.findByPaymentIdOrderByOccurredAtDesc(id).stream()
                .map(h -> new StatusHistory(h.getId(), h.getPreviousStatus(), canonical(h.getNewStatus()), h.getReason(), h.getActorId(), h.getOccurredAt())).toList();
    }

    @Transactional
    public Reconciliation reconcile(UUID actor, UUID id, ReconcileRequest request, String remote) {
        PaymentTransaction payment = require(id); String reference = request.gatewayReference().trim();
        String gatewayStatus = request.gatewayStatus().trim().toUpperCase(Locale.ROOT);
        PaymentReconciliation entry = reconciliations.save(new PaymentReconciliation(id, reference, gatewayStatus,
                request.result(), request.reason().trim(), actor));
        audits.save(new AdminAuditRecord(actor, "PAYMENT_RECONCILIATION_RECORDED", "PAYMENT", payment.getTransactionId(),
                null, "gateway=" + reference + "; status=" + gatewayStatus + "; result=" + request.result()
                        + "; reason=" + request.reason().trim(), remote));
        return reconciliationView(entry);
    }

    private PaymentTransaction require(UUID id) { return payments.findById(id).orElseThrow(() -> new NotFoundException("Payment transaction not found.")); }
    private View view(PaymentTransaction payment) {
        UserAccount customer = users.findById(payment.getCustomerId()).orElse(null);
        Booking booking = payment.getBookingId() == null ? null : bookings.findById(payment.getBookingId()).orElse(null);
        long duplicates = callbacks.findByPaymentIdOrderByReceivedAtDesc(payment.getId()).stream().filter(PaymentCallbackReceipt::isDuplicateDelivery).count();
        return new View(payment.getId(), payment.getTransactionId(), payment.getBookingId(), booking == null ? null : booking.getBookingReference(),
                payment.getCustomerId(), customer == null ? null : customer.getFullName(), customer == null ? null : customer.getEmail(),
                payment.getAmount(), payment.getCurrency(), payment.getPaymentMethod(), payment.getGateway(), payment.getGatewayReference(),
                canonical(payment.getStatus()), payment.getFailureReason(), duplicates, payment.getCreatedAt(), payment.getUpdatedAt());
    }
    private PaymentStatus canonical(PaymentStatus status) { return status == PaymentStatus.SUCCEEDED ? PaymentStatus.PAID : status; }
    private Reconciliation reconciliationView(PaymentReconciliation r) {
        return new Reconciliation(r.getId(), r.getGatewayReference(), r.getGatewayStatus(), r.getResult(), r.getReason(), r.getReviewedBy(), r.getReconciledAt());
    }
}
