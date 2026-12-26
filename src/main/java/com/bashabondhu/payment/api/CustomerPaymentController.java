package com.bashabondhu.payment.api;

import com.bashabondhu.booking.persistence.BookingRepository;
import com.bashabondhu.payment.domain.PaymentTransaction;
import com.bashabondhu.payment.persistence.PaymentTransactionRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/payments")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerPaymentController {
    private final PaymentTransactionRepository payments;
    private final BookingRepository bookings;

    public CustomerPaymentController(PaymentTransactionRepository payments, BookingRepository bookings) {
        this.payments = payments;
        this.bookings = bookings;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<PaymentView> mine(@AuthenticationPrincipal UUID customerId) {
        return payments.findByCustomerIdOrderByCreatedAtDesc(customerId).stream().map(payment -> {
            String bookingReference = bookings.findById(payment.getBookingId())
                    .filter(booking -> booking.getCustomerId().equals(customerId))
                    .map(booking -> booking.getBookingReference()).orElse(null);
            return new PaymentView(payment.getId(), payment.getTransactionId(), payment.getBookingId(),
                    bookingReference, payment.getAmount(), payment.getCurrency(), payment.getPaymentMethod(),
                    payment.getStatus().name(), payment.getCreatedAt());
        }).toList();
    }

    public record PaymentView(UUID id, String transactionId, UUID bookingId, String bookingReference,
                              BigDecimal amount, String currency, String paymentMethod, String status,
                              Instant paymentDate) {}
}
