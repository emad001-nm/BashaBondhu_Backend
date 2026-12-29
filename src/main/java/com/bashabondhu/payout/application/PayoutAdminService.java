package com.bashabondhu.payout.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.commission.persistence.CommissionLedgerRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.payout.api.PayoutAdminDtos.*;
import com.bashabondhu.payout.domain.PayoutHistory;
import com.bashabondhu.payout.domain.PayoutInformationStatus;
import com.bashabondhu.payout.domain.PayoutRequest;
import com.bashabondhu.payout.domain.PayoutStatus;
import com.bashabondhu.payout.persistence.PayoutHistoryRepository;
import com.bashabondhu.payout.persistence.PayoutRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class PayoutAdminService {
    private final PayoutRepository payouts;
    private final PayoutHistoryRepository history;
    private final UserAccountRepository users;
    private final CommissionLedgerRepository commissions;
    private final AdminAuditRepository audits;
    private final MongoTemplate mongo;

    public PayoutAdminService(PayoutRepository payouts,
                              PayoutHistoryRepository history,
                              UserAccountRepository users,
                              CommissionLedgerRepository commissions,
                              AdminAuditRepository audits,
                              MongoTemplate mongo) {
        this.payouts = payouts;
        this.history = history;
        this.users = users;
        this.commissions = commissions;
        this.audits = audits;
        this.mongo = mongo;
    }

    @Transactional(readOnly = true)
    public Summary summary() {
        return new Summary(
                payouts.count(),
                payouts.countByStatus(PayoutStatus.REQUESTED) + payouts.countByStatus(PayoutStatus.UNDER_REVIEW),
                payouts.countByStatus(PayoutStatus.APPROVED),
                payouts.countByStatus(PayoutStatus.REJECTED),
                payouts.countByStatus(PayoutStatus.PROCESSING),
                payouts.countByStatus(PayoutStatus.PAID) + payouts.countByStatus(PayoutStatus.COMPLETED));
    }

    @Transactional(readOnly = true)
    public Page<View> list(String query, PayoutStatus status, Pageable pageable) {
        String value = query == null ? "" : query.trim();
        Set<UUID> providerIds = matchingProviders(value.toLowerCase(Locale.ROOT));
        List<Criteria> filters = new ArrayList<>();
        if (!value.isBlank()) {
            List<Criteria> ors = new ArrayList<>();
            ors.add(Criteria.where("request_reference").regex(Pattern.quote(value), "i"));
            if (!providerIds.isEmpty()) ors.add(Criteria.where("provider_id").in(providerIds));
            filters.add(new Criteria().orOperator(ors));
        }
        if (status != null) filters.add(Criteria.where("status").is(status));
        Query mongoQuery = new Query();
        if (!filters.isEmpty()) mongoQuery.addCriteria(new Criteria().andOperator(filters));
        long total = mongo.count(mongoQuery, PayoutRequest.class);
        mongoQuery.with(pageable);
        List<PayoutRequest> rows = mongo.find(mongoQuery, PayoutRequest.class);
        Set<UUID> rowProviderIds = rows.stream().map(PayoutRequest::getProviderId).filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
        Map<UUID, UserAccount> providerMap = new HashMap<>();
        users.findAllById(rowProviderIds).forEach(provider -> providerMap.put(provider.getId(), provider));
        List<View> result = rows.stream().map(payout -> view(payout, providerMap.get(payout.getProviderId()))).toList();
        return new org.springframework.data.domain.PageImpl<>(result, pageable, total);
    }

    @Transactional(readOnly = true)
    public View detail(UUID id) { return view(require(id)); }

    @Transactional(readOnly = true)
    public List<View> providerRequests(UUID providerId) {
        requireProvider(providerId);
        return payouts.findByProviderIdOrderByCreatedAtDesc(providerId).stream().map(this::view).toList();
    }

    @Transactional
    public View requestPayout(UUID providerId, ProviderRequest request, String remote) {
        UserAccount provider = requireProvider(providerId);
        if (provider.getStatus() != AccountStatus.ACTIVE)
            throw new ConflictException("Only active provider accounts can request a payout.");
        String currency = request.currency().toUpperCase(Locale.ROOT);
        Balance balance = balance(providerId, currency);
        if (request.amount().compareTo(balance.available()) > 0)
            throw new ConflictException("Requested amount exceeds your available balance.");
        if (!request.destinationMasked().contains("*") && !request.destinationMasked().contains("•"))
            throw new IllegalArgumentException("Enter a masked payout destination; full account numbers are not accepted here.");
        PayoutRequest payout = new PayoutRequest(
                "PO-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT),
                providerId, request.amount(), currency, request.payoutMethod(),
                request.accountHolder(), request.destinationMasked());
        payout = payouts.save(payout);
        history.save(new PayoutHistory(payout.getId(), null, PayoutStatus.REQUESTED,
                "Provider requested a payout.", null, providerId));
        audits.save(new AdminAuditRecord(providerId, "PAYOUT_REQUESTED", "PAYOUT",
                payout.getRequestReference(), null, payout.getAmount() + " " + currency, remote));
        return view(payout);
    }

    @Transactional(readOnly = true)
    public Balance balance(UUID providerId, String currency) {
        UserAccount provider = users.findById(providerId).filter(user -> user.getRole() == Role.PROVIDER)
                .orElseThrow(() -> new NotFoundException("Provider not found."));
        String code = currency.toUpperCase(Locale.ROOT);
        BigDecimal earnings = commissions.providerEarnings(providerId, code);
        BigDecimal paid = zero(payouts.sumForProvider(providerId, code, List.of(PayoutStatus.PAID, PayoutStatus.COMPLETED)));
        BigDecimal reserved = zero(payouts.sumForProvider(providerId, code,
                List.of(PayoutStatus.REQUESTED, PayoutStatus.UNDER_REVIEW, PayoutStatus.APPROVED, PayoutStatus.PROCESSING)));
        return new Balance(providerId, provider.getFullName(), code, earnings, paid, reserved,
                earnings.subtract(paid).subtract(reserved));
    }

    @Transactional(readOnly = true)
    public List<History> history(UUID id) {
        require(id);
        return history.findByPayoutIdOrderByOccurredAtDesc(id).stream()
                .map(item -> new History(item.getId(), item.getPreviousStatus(), item.getNewStatus(),
                        item.getReason(), item.getTransferReference(), item.getChangedBy(), item.getOccurredAt()))
                .toList();
    }

    @Transactional
    public View decide(UUID actor, UUID id, Decision request, String remote) {
        PayoutRequest payout = require(id);
        PayoutStatus previous = payout.getStatus(), next = request.status();
        boolean valid = (previous == PayoutStatus.REQUESTED
                && (next == PayoutStatus.UNDER_REVIEW || next == PayoutStatus.APPROVED || next == PayoutStatus.REJECTED))
                || (previous == PayoutStatus.UNDER_REVIEW && (next == PayoutStatus.APPROVED || next == PayoutStatus.REJECTED))
                || (previous == PayoutStatus.APPROVED && next == PayoutStatus.PROCESSING)
                || (previous == PayoutStatus.PROCESSING && (next == PayoutStatus.PAID || next == PayoutStatus.COMPLETED));
        if (!valid) throw new ConflictException("This payout status change is not allowed.");
        if (next == PayoutStatus.APPROVED) {
            if (payout.getInformationStatus() != PayoutInformationStatus.VERIFIED)
                throw new ConflictException("Verify payout information before approval.");
            if (balance(payout.getProviderId(), payout.getCurrency()).available().signum() < 0)
                throw new ConflictException("The requested payout exceeds the provider's available balance.");
        }
        if ((next == PayoutStatus.PAID || next == PayoutStatus.COMPLETED)
                && (request.transferReference() == null || request.transferReference().isBlank()))
            throw new IllegalArgumentException("Enter the gateway or bank transfer reference before confirming completion.");
        String transfer = request.transferReference() == null ? null : request.transferReference().trim();
        String reason = request.reason().trim();
        payout.transition(next, transfer);
        payout = payouts.save(payout);
        history.save(new PayoutHistory(id, previous, next, reason, transfer, actor));
        audits.save(new AdminAuditRecord(actor, "PAYOUT_STATUS_CHANGED", "PAYOUT",
                payout.getRequestReference(), previous.name(),
                next.name() + "; reason=" + reason + (transfer == null ? "" : "; transfer=" + transfer), remote));
        return view(payout);
    }

    @Transactional
    public View verifyInformation(UUID actor, UUID id, VerifyInformation request, String remote) {
        PayoutRequest payout = require(id);
        if (payout.getStatus() != PayoutStatus.REQUESTED && payout.getStatus() != PayoutStatus.UNDER_REVIEW)
            throw new ConflictException("Payout information can only be reviewed while the request is awaiting a decision.");
        PayoutInformationStatus previous = payout.getInformationStatus();
        if (previous == request.status())
            throw new ConflictException("Payout information already has this review status.");
        payout.verifyInformation(request.status());
        payout = payouts.save(payout);
        audits.save(new AdminAuditRecord(actor, "PAYOUT_INFORMATION_REVIEWED", "PAYOUT",
                payout.getRequestReference(), previous.name(),
                request.status().name() + "; reason=" + request.reason().trim(), remote));
        return view(payout);
    }

    private Set<UUID> matchingProviders(String query) {
        return users.findMatchingIds(Role.PROVIDER, query, 500);
    }

    private PayoutRequest require(UUID id) {
        return payouts.findById(id).orElseThrow(() -> new NotFoundException("Payout request not found."));
    }

    private UserAccount requireProvider(UUID id) {
        return users.findById(id).filter(user -> user.getRole() == Role.PROVIDER)
                .orElseThrow(() -> new NotFoundException("Provider account not found."));
    }

    private View view(PayoutRequest payout) {
        UserAccount provider = users.findById(payout.getProviderId()).orElse(null);
        return view(payout, provider);
    }

    private View view(PayoutRequest payout, UserAccount provider) {
        return new View(payout.getId(), payout.getRequestReference(), payout.getProviderId(),
                provider == null ? null : provider.getFullName(), provider == null ? null : provider.getEmail(),
                payout.getAmount(), payout.getCurrency(), payout.getPayoutMethod(), payout.getAccountHolder(),
                payout.getDestinationMasked(), payout.getInformationStatus(), payout.getStatus(),
                payout.getTransferReference(), payout.getCreatedAt(), payout.getUpdatedAt());
    }

    private BigDecimal zero(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }
}
