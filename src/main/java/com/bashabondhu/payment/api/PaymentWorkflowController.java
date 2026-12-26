package com.bashabondhu.payment.api;

import com.bashabondhu.payment.api.PaymentWorkflowDtos.View;
import com.bashabondhu.payment.application.CashPaymentService;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class PaymentWorkflowController {
    private final CashPaymentService cashPayments;
    public PaymentWorkflowController(CashPaymentService cashPayments) { this.cashPayments = cashPayments; }

    @PostMapping("/provider/bookings/{bookingId}/cash-payment")
    @PreAuthorize("hasRole('PROVIDER')")
    public View recordCashDue(@AuthenticationPrincipal UUID providerId, @PathVariable UUID bookingId,
            jakarta.servlet.http.HttpServletRequest http) {
        return cashPayments.recordCashDue(providerId, bookingId, http.getRemoteAddr());
    }

    @PostMapping("/customer/payments/{paymentId}/confirm-cash")
    @PreAuthorize("hasRole('CUSTOMER')")
    public View confirmCashPaid(@AuthenticationPrincipal UUID customerId, @PathVariable UUID paymentId,
            jakarta.servlet.http.HttpServletRequest http) {
        return cashPayments.confirmCashPaid(customerId, paymentId, http.getRemoteAddr());
    }
}
