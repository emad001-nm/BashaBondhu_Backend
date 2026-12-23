package com.bashabondhu.provider.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.provider.api.ChangeProviderStatusRequest;
import com.bashabondhu.provider.api.ProviderAccountView;
import com.bashabondhu.provider.api.ProviderAuditView;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ProviderManagementService {
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;

    public ProviderManagementService(UserAccountRepository users, AdminAuditRepository audits) {
        this.users = users;
        this.audits = audits;
    }

    @Transactional(readOnly = true)
    public Page<ProviderAccountView> list(String query, AccountStatus status, Pageable pageable) {
        Specification<UserAccount> filters = (root, criteria, builder) -> {
            List<Predicate> terms = new ArrayList<>();
            terms.add(builder.equal(root.get("role"), Role.PROVIDER));
            if (status != null) terms.add(builder.equal(root.get("status"), status));
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase() + "%";
                List<Predicate> search = new ArrayList<>(List.of(
                        builder.like(builder.lower(root.get("fullName")), pattern),
                        builder.like(builder.lower(root.get("email")), pattern),
                        builder.like(builder.lower(root.get("phone")), pattern)));
                try { search.add(builder.equal(root.get("id"), UUID.fromString(query.trim()))); }
                catch (IllegalArgumentException ignored) { /* Keep text search active. */ }
                terms.add(builder.or(search.toArray(Predicate[]::new)));
            }
            return builder.and(terms.toArray(Predicate[]::new));
        };
        return users.findAll(filters, pageable).map(this::view);
    }

    @Transactional(readOnly = true)
    public ProviderAccountView profile(UUID id) { return view(requireProvider(id)); }

    @Transactional(readOnly = true)
    public Page<ProviderAuditView> history(UUID id, Pageable pageable) {
        requireProvider(id);
        return audits.findByEntityTypeIgnoreCaseAndEntityIdOrderByOccurredAtDesc("USER", id.toString(), pageable)
                .map(row -> new ProviderAuditView(row.getId(), row.getActorId(), row.getActionType(), row.getEntityType(),
                        row.getEntityId(), row.getPreviousValue(), row.getNewValue(), row.getRemoteAddress(), row.getOccurredAt()));
    }

    @Transactional
    public ProviderAccountView changeStatus(UUID actorId, UUID id, ChangeProviderStatusRequest request, String remoteAddress) {
        if (actorId.equals(id)) throw new ConflictException("You cannot change your own account status.");
        UserAccount provider = requireProvider(id);
        if (request.status() == AccountStatus.DELETED) {
            throw new ConflictException("Provider deletion requires a retention-policy workflow.");
        }
        if (provider.getStatus() == AccountStatus.DELETED) {
            throw new ConflictException("Deleted providers cannot be restored from this screen.");
        }
        if (provider.getStatus() != request.status()) {
            AccountStatus previous = provider.getStatus();
            provider.setStatus(request.status());
            users.save(provider);
            audits.save(new AdminAuditRecord(actorId, "PROVIDER_STATUS_CHANGED", "USER", id.toString(),
                    previous.name(), request.status().name() + ": " + request.reason().trim(), remoteAddress));
        }
        return view(provider);
    }

    private UserAccount requireProvider(UUID id) {
        UserAccount user = users.findById(id).orElseThrow(() -> new NotFoundException("Provider not found."));
        if (user.getRole() != Role.PROVIDER) throw new NotFoundException("Provider not found.");
        return user;
    }

    private ProviderAccountView view(UserAccount provider) {
        return new ProviderAccountView(provider.getId(), provider.getFullName(), provider.getEmail(), provider.getPhone(),
                provider.getRole(), provider.getStatus(), provider.isEmailVerified(), provider.getCreatedAt());
    }
}
