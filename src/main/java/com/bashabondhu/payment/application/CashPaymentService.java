package com.bashabondhu.payment.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.domain.BookingStatus;
import com.bashabondhu.booking.domain.BookingStatusHistory;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.booking.persistence.BookingStatusHistoryRepository;
import com.bashabondhu.commission.application.CommissionCalculationService;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.payment.api.PaymentWorkflowDtos.View;
import com.bashabondhu.payment.domain.PaymentStatus;
import com.bashabondhu.payment.domain.PaymentStatusHistory;
import com.bashabondhu.payment.domain.PaymentTransaction;
import com.bashabondhu.payment.persistence.PaymentStatusHistoryRepository;
import com.bashabondhu.payment.persistence.PaymentTransactionRepository;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CashPaymentService {
    private final UserAccountRepository users;
    private final BookingRepository bookings;
    private final BookingStatusHistoryRepository bookingHistory;
    private final PaymentTransactionRepository payments;
    private final PaymentStatusHistoryRepository paymentHistory;
    private final CommissionCalculationService commissions;
    private final AdminAuditRepository audits;

    public CashPaymentService(UserAccountRepository users, BookingRepository bookings,
            BookingStatusHistoryRepository bookingHistory, PaymentTransactionRepository payments,
            PaymentStatusHistoryRepository paymentHistory, CommissionCalculationService commissions,
            AdminAuditRepository audits) {
        this.users = users; this.bookings = bookings; this.bookingHistory = bookingHistory;
        this.payments = payments; this.paymentHistory = paymentHistory; this.commissions = commissions; this.audits = audits;
    }

    @Transactional
    public View recordCashDue(UUID providerId, UUID bookingId, String remoteAddress) {
        requireRole(providerId, Role.PROVIDER);
        Booking booking = bookings.findByIdForUpdate(bookingId).orElseThrow(() -> new NotFoundException("Booking not found."));
        if (!providerId.equals(booking.getProviderId())) throw new NotFoundException("Booking not found.");
        if (booking.getStatus() != BookingStatus.COMPLETED && booking.getStatus() != BookingStatus.CUSTOMER_CONFIRMED)
            throw new ConflictException("Cash payment can only be recorded after service completion.");
        var existing = payments.findByBookingIdOrderByCreatedAtDesc(bookingId).stream()
                .filter(payment -> payment.getPaymentMethod().equalsIgnoreCase("CASH"))
                .findFirst();
        if (existing.isPresent()) return view(existing.get(), booking);
        if (booking.getBookingValue() == null || booking.getBookingValue().signum() <= 0)
            throw new ConflictException("A positive agreed booking amount is required before recording payment.");
        PaymentTransaction payment = payments.save(new PaymentTransaction(transactionReference(), bookingId,
                booking.getCustomerId(), booking.getBookingValue().setScale(2, RoundingMode.HALF_UP), "BDT",
                "CASH", "OFFLINE", null, PaymentStatus.PENDING, null));
        paymentHistory.save(new PaymentStatusHistory(payment.getId(), null, PaymentStatus.PENDING,
                "Provider recorded cash due after service completion.", providerId));
        audits.save(new AdminAuditRecord(providerId, "CASH_PAYMENT_DUE_RECORDED", "PAYMENT",
                payment.getTransactionId(), null, "amount=" + payment.getAmount() + " BDT; booking=" + booking.getBookingReference(), remoteAddress));
        return view(payment, booking);
    }

    @Transactional
    public View confirmCashPaid(UUID customerId, UUID paymentId, String remoteAddress) {
        requireRole(customerId, Role.CUSTOMER);
        PaymentTransaction payment = payments.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new NotFoundException("Payment transaction not found."));
        if (!customerId.equals(payment.getCustomerId())) throw new NotFoundException("Payment transaction not found.");
        Booking booking = bookings.findByIdForUpdate(payment.getBookingId())
                .orElseThrow(() -> new NotFoundException("Booking not found."));
        if (!payment.getPaymentMethod().equalsIgnoreCase("CASH")) throw new ConflictException("This is not a cash payment.");
        if (payment.getStatus() == PaymentStatus.PAID || payment.getStatus() == PaymentStatus.SUCCEEDED)
            return view(payment, booking);
        if (payment.getStatus() != PaymentStatus.PENDING)
            throw new ConflictException("Only a pending cash payment can be confirmed.");

        payment.transition(PaymentStatus.PAID, null, null);
        payment = payments.save(payment);
        paymentHistory.save(new PaymentStatusHistory(paymentId, PaymentStatus.PENDING, PaymentStatus.PAID,
                "Customer confirmed cash payment after service.", customerId));
        commissions.calculateAndRecord(paymentId, booking.getServiceId(), booking.getProviderId(), Instant.now());
        if (booking.getStatus() == BookingStatus.CUSTOMER_CONFIRMED || booking.getStatus() == BookingStatus.COMPLETED) {
            BookingStatus previousBookingStatus = booking.getStatus();
            booking.changeStatus(BookingStatus.CLOSED, "Cash payment confirmed.");
            booking = bookings.save(booking);
            bookingHistory.save(new BookingStatusHistory(booking.getId(), previousBookingStatus,
                    BookingStatus.CLOSED, "Customer confirmed cash payment " + payment.getTransactionId() + ".",
                    customerId, Role.CUSTOMER.name()));
        }
        audits.save(new AdminAuditRecord(customerId, "CASH_PAYMENT_CONFIRMED", "PAYMENT", payment.getTransactionId(),
                PaymentStatus.PENDING.name(), PaymentStatus.PAID.name() + "; booking=" + booking.getBookingReference(), remoteAddress));
        return view(payment, booking);
    }

    private void requireRole(UUID id, Role role) {
        users.findById(id).filter(user -> user.getStatus() == AccountStatus.ACTIVE && user.getRole() == role)
                .orElseThrow(() -> new NotFoundException("Active account not found."));
    }
    private View view(PaymentTransaction payment, Booking booking) {
        return new View(payment.getId(), payment.getTransactionId(), booking.getId(), booking.getBookingReference(),
                payment.getAmount(), payment.getCurrency(), payment.getPaymentMethod(), payment.getStatus(),
                payment.getCreatedAt(), payment.getUpdatedAt());
    }
    private String transactionReference() { return "BBP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 18).toUpperCase(); }
}
