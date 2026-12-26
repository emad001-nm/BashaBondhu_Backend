package com.bashabondhu.provider.api;

import com.bashabondhu.booking.domain.Booking;
import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.commission.domain.CommissionLedgerEntry;
import com.bashabondhu.commission.persistence.CommissionLedgerRepository;
import com.bashabondhu.payment.domain.PaymentTransaction;
import com.bashabondhu.payment.persistence.PaymentTransactionRepository;
import com.bashabondhu.payout.api.PayoutAdminDtos.Balance;
import com.bashabondhu.payout.application.PayoutAdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/provider/finance")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderFinanceController {
    private final CommissionLedgerRepository ledger;
    private final PaymentTransactionRepository payments;
    private final BookingRepository bookings;
    private final PayoutAdminService payouts;

    public ProviderFinanceController(CommissionLedgerRepository ledger, PaymentTransactionRepository payments,
                                     BookingRepository bookings, PayoutAdminService payouts) {
        this.ledger = ledger; this.payments = payments; this.bookings = bookings; this.payouts = payouts;
    }

    @GetMapping
    public Summary summary(@AuthenticationPrincipal UUID providerId,
                           @RequestParam(defaultValue = "BDT") String currency) {
        String code = currency.toUpperCase(java.util.Locale.ROOT);
        List<CommissionLedgerEntry> rows = ledger.findAllByProviderIdOrderByRecordedAtDesc(providerId).stream()
                .filter(item -> item.getCurrency().equalsIgnoreCase(code)).toList();
        BigDecimal gross = rows.stream().map(CommissionLedgerEntry::getGrossAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal commission = rows.stream().map(CommissionLedgerEntry::getCommissionAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal net = rows.stream().map(CommissionLedgerEntry::getProviderEarnings).reduce(BigDecimal.ZERO, BigDecimal::add);
        Balance balance = payouts.balance(providerId, code);
        return new Summary(code, gross, commission, net, net, BigDecimal.ZERO, balance.available(), balance.paidOut(), rows.size());
    }

    @GetMapping("/transactions")
    public List<Transaction> transactions(@AuthenticationPrincipal UUID providerId,
                                          @RequestParam(defaultValue = "BDT") String currency) {
        return ledger.findAllByProviderIdOrderByRecordedAtDesc(providerId).stream()
                .filter(item -> item.getCurrency().equalsIgnoreCase(currency))
                .map(this::transaction).toList();
    }

    private Transaction transaction(CommissionLedgerEntry entry) {
        PaymentTransaction payment = entry.getPaymentId() == null ? null : payments.findById(entry.getPaymentId()).orElse(null);
        Booking booking = entry.getBookingId() == null ? null : bookings.findById(entry.getBookingId()).orElse(null);
        return new Transaction(entry.getId(), payment == null ? null : payment.getTransactionId(), entry.getBookingId(),
                booking == null ? null : booking.getBookingReference(), entry.getGrossAmount(), entry.getCommissionAmount(),
                entry.getProviderEarnings(), entry.getCurrency(), payment == null ? entry.getRecordedAt() : payment.getUpdatedAt(),
                payment == null ? "RECORDED" : payment.getStatus().name(), payment == null ? null : payment.getPaymentMethod());
    }

    public record Summary(String currency, BigDecimal totalGrossEarnings, BigDecimal platformCommission,
                          BigDecimal netEarnings, BigDecimal completedJobEarnings, BigDecimal pendingEarnings,
                          BigDecimal availableBalance, BigDecimal paidAmount, long earningRecords) {}
    public record Transaction(UUID id, String transactionReference, UUID bookingId, String bookingReference,
                              BigDecimal grossServiceAmount, BigDecimal platformCommission, BigDecimal providerEarning,
                              String currency, java.time.Instant paymentDate, String status, String paymentMethod) {}
}
