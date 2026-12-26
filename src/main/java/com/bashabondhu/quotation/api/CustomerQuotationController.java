package com.bashabondhu.quotation.api;

import com.bashabondhu.quotation.api.QuotationAdminDtos.CustomerDecision;
import com.bashabondhu.quotation.api.QuotationAdminDtos.ParticipantView;
import com.bashabondhu.quotation.application.QuotationWorkflowService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerQuotationController {
    private final QuotationWorkflowService quotations;
    public CustomerQuotationController(QuotationWorkflowService quotations) { this.quotations = quotations; }

    @GetMapping("/bookings/{bookingId}/quotations")
    public List<ParticipantView> compare(@AuthenticationPrincipal UUID customerId, @PathVariable UUID bookingId) {
        return quotations.compareForCustomer(customerId, bookingId);
    }

    @PatchMapping("/quotations/{id}/decision")
    public ParticipantView decide(@AuthenticationPrincipal UUID customerId, @PathVariable UUID id,
            @Valid @RequestBody CustomerDecision request) {
        return quotations.decide(customerId, id, request);
    }
}
