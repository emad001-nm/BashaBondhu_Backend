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
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
        Page<PaymentTransaction> page = payments.search(query, status, failedOnly, awaitingReconciliation, pageable);
        List<PaymentTransaction> rows = page.getContent();
        if (rows.isEmpty()) return page.map(this::view);
        Set<UUID> paymentIds = rows.stream().map(PaymentTransaction::getId).collect(Collectors.toSet());
        Set<UUID> customerIds = rows.stream().map(PaymentTransaction::getCustomerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<UUID> bookingIds = rows.stream().map(PaymentTransaction::getBookingId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<UUID, UserAccount> customerMap = new HashMap<>();
        users.findAllById(customerIds).forEach(user -> customerMap.put(user.getId(), user));
        Map<UUID, Booking> bookingMap = new HashMap<>();
        bookings.findAllById(bookingIds).forEach(booking -> bookingMap.put(booking.getId(), booking));
        Map<UUID, Long> duplicateCounts = callbacks.findByPaymentIdInAndDuplicateDeliveryTrue(paymentIds).stream()
                .collect(Collectors.groupingBy(PaymentCallbackReceipt::getPaymentId, Collectors.counting()));
        List<View> result = rows.stream().map(payment -> view(payment, customerMap.get(payment.getCustomerId()),
                bookingMap.get(payment.getBookingId()), duplicateCounts.getOrDefault(payment.getId(), 0L))).toList();
        return new org.springframework.data.domain.PageImpl<>(result, pageable, page.getTotalElements());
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
        return view(payment, customer, booking, duplicates);
    }
    private View view(PaymentTransaction payment, UserAccount customer, Booking booking, long duplicates) {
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
