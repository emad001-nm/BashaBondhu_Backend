package com.bashabondhu.quotation.api;

import com.bashabondhu.quotation.api.QuotationAdminDtos.DraftRequest;
import com.bashabondhu.quotation.api.QuotationAdminDtos.DraftEditRequest;
import com.bashabondhu.quotation.api.QuotationAdminDtos.SubmitRequest;
import com.bashabondhu.quotation.api.QuotationAdminDtos.ParticipantView;
import com.bashabondhu.quotation.application.QuotationWorkflowService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/provider/quotations")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderQuotationController {
    private final QuotationWorkflowService quotations;
    public ProviderQuotationController(QuotationWorkflowService quotations) { this.quotations = quotations; }

    @GetMapping
    public List<ParticipantView> mine(@AuthenticationPrincipal UUID providerId) {
        return quotations.providerQuotes(providerId);
    }

    @PostMapping
    public ParticipantView draft(@AuthenticationPrincipal UUID providerId, @Valid @RequestBody DraftRequest request) {
        return quotations.createDraft(providerId, request);
    }

    @PutMapping("/{id}")
    public ParticipantView editDraft(@AuthenticationPrincipal UUID providerId, @PathVariable UUID id,
            @Valid @RequestBody DraftEditRequest request) {
        return quotations.editDraft(providerId, id, request);
    }

    @PostMapping("/{id}/submit")
    public ParticipantView submit(@AuthenticationPrincipal UUID providerId, @PathVariable UUID id,
            @Valid @RequestBody(required = false) SubmitRequest request) {
        return quotations.submit(providerId, id, request == null ? null : request.validityDays());
    }
}
