package com.bashabondhu.provider.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.provider.api.ProviderCapabilityDecisionRequest;
import com.bashabondhu.provider.api.ProviderCapabilityRequest;
import com.bashabondhu.provider.api.ProviderCapabilityView;
import com.bashabondhu.provider.domain.ProviderCapabilityStatus;
import com.bashabondhu.provider.domain.ProviderServiceCapability;
import com.bashabondhu.provider.persistence.ProviderServiceCapabilityRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProviderCapabilityService {
    private final ProviderServiceCapabilityRepository capabilities;
    private final ServiceOfferingRepository services;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    public ProviderCapabilityService(ProviderServiceCapabilityRepository capabilities, ServiceOfferingRepository services,
            UserAccountRepository users, AdminAuditRepository audits) {
        this.capabilities = capabilities; this.services = services; this.users = users; this.audits = audits;
    }
    @Transactional(readOnly = true)
    public List<ProviderCapabilityView> mine(UUID providerId) {
        requireProvider(providerId);
        return capabilities.findByProviderIdOrderByUpdatedAtDesc(providerId).stream().map(this::view).toList();
    }
    @Transactional
    public ProviderCapabilityView submit(UUID providerId, UUID serviceId, ProviderCapabilityRequest request) {
        requireProvider(providerId);
        ServiceOffering offering = services.findByIdAndActiveTrue(serviceId)
                .orElseThrow(() -> new NotFoundException("Active catalogue service not found."));
        if (request.proposedPrice() != null && request.proposedPrice().precision() > 12)
            throw new ConflictException("The proposed price is too large.");
        ProviderServiceCapability item = capabilities.findByProviderIdAndServiceId(providerId, serviceId).orElse(null);
        if (item == null) item = new ProviderServiceCapability(providerId, serviceId, request.experienceYears(), request.proposedPrice(), request.enabled());
        else item.submit(request.experienceYears(), request.proposedPrice(), request.enabled());
        return view(capabilities.save(item));
    }
    @Transactional(readOnly = true)
    public List<ProviderCapabilityView> pending() {
        return capabilities.findByStatusOrderByUpdatedAtAsc(ProviderCapabilityStatus.PENDING).stream().map(this::view).toList();
    }
    @Transactional
    public ProviderCapabilityView decide(UUID actorId, UUID capabilityId, ProviderCapabilityDecisionRequest request, String remoteAddress) {
        ProviderServiceCapability item = capabilities.findById(capabilityId)
                .orElseThrow(() -> new NotFoundException("Provider capability not found."));
        if (request.status() != ProviderCapabilityStatus.APPROVED && request.status() != ProviderCapabilityStatus.REJECTED)
            throw new ConflictException("A capability review must approve or reject the submission.");
        if (item.getStatus() != ProviderCapabilityStatus.PENDING) throw new ConflictException("This capability has already been reviewed.");
        ProviderCapabilityStatus previous = item.getStatus(); item.decide(request.status(), request.reason().trim());
        capabilities.save(item);
        audits.save(new AdminAuditRecord(actorId, "PROVIDER_CAPABILITY_" + request.status(), "PROVIDER_CAPABILITY",
                item.getId().toString(), previous.name(), request.status().name() + ": " + request.reason().trim(), remoteAddress));
        return view(item);
    }
    private void requireProvider(UUID id) {
        users.findById(id).filter(user -> user.getRole() == Role.PROVIDER)
                .orElseThrow(() -> new NotFoundException("Provider account not found."));
    }
    private ProviderCapabilityView view(ProviderServiceCapability item) {
        ServiceOffering service = services.findById(item.getServiceId()).orElse(null);
        return new ProviderCapabilityView(item.getId(), item.getProviderId(), item.getServiceId(),
                service == null ? null : service.getName(), service == null ? null : service.getCategorySlug(),
                item.getExperienceYears(), item.getProposedPrice(), item.isEnabled(), item.getStatus(),
                item.getDecisionReason(), item.getUpdatedAt());
    }
}
