package com.bashabondhu.provider.application;

import com.bashabondhu.admin.domain.AdminAuditRecord;
import com.bashabondhu.admin.persistence.AdminAuditRepository;
import com.bashabondhu.auth.domain.Role;
import com.bashabondhu.auth.persistence.UserAccountRepository;
import com.bashabondhu.common.exception.ConflictException;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.provider.api.VerificationDocumentView;
import com.bashabondhu.provider.api.VerificationUploadRequest;
import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.auth.domain.UserAccount;
import com.bashabondhu.provider.domain.ProviderVerificationDocument;
import com.bashabondhu.provider.persistence.ProviderVerificationDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;

@Service
public class ProviderVerificationService {
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final List<String> ALLOWED_TYPES = List.of("application/pdf", "image/jpeg", "image/png");
    private final ProviderVerificationDocumentRepository documents;
    private final UserAccountRepository users;
    private final AdminAuditRepository audits;
    private final CloudinaryPrivateStorage storage;

    public ProviderVerificationService(ProviderVerificationDocumentRepository documents, UserAccountRepository users,
                                       AdminAuditRepository audits, CloudinaryPrivateStorage storage) {
        this.documents = documents;
        this.users = users;
        this.audits = audits;
        this.storage = storage;
    }

    @Transactional
    public UploadUrl initiateUpload(UUID providerId, VerificationUploadRequest request, String remoteAddress) {
        UserAccount provider = users.findById(providerId)
                .filter(user -> user.getRole() == Role.PROVIDER)
                .orElseThrow(() -> new NotFoundException("Provider account not found."));
        if (provider.getStatus() == AccountStatus.INACTIVE) {
            provider.setStatus(AccountStatus.PENDING_VERIFICATION);
            users.save(provider);
            audits.save(new AdminAuditRecord(providerId, "PROVIDER_VERIFICATION_RESUBMITTED", "USER",
                    providerId.toString(), AccountStatus.INACTIVE.name(), AccountStatus.PENDING_VERIFICATION.name(), remoteAddress));
        }
        if (request.sizeBytes() > MAX_FILE_SIZE) throw new ConflictException("Verification documents must be 10 MB or smaller.");
        String contentType = request.contentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(contentType)) throw new ConflictException("Only PDF, JPG and PNG documents are accepted.");
        String filename = Normalizer.normalize(request.filename(), Normalizer.Form.NFKC).replaceAll("[/\\\\\\p{Cntrl}]", "_");
        String id = UUID.randomUUID().toString();
        String key = storage.keyWithExtension("provider-verification/" + providerId + "/" + id, contentType);
        ProviderVerificationDocument doc = documents.save(new ProviderVerificationDocument(providerId,
                request.documentType().trim(), key, filename, contentType));
        String url = storage.uploadUrl(key, contentType);
        audits.save(new AdminAuditRecord(providerId, "PROVIDER_DOCUMENT_UPLOAD_URL_CREATED", "PROVIDER_DOCUMENT",
                doc.getId().toString(), null, request.documentType().trim(), remoteAddress));
        return new UploadUrl(doc.getId(), url, 3600);
    }

    @Transactional(readOnly = true)
    public List<VerificationDocumentView> documents(UUID providerId) {
        requireProvider(providerId);
        return documents.findByProviderIdOrderByUploadedAtDesc(providerId).stream().map(this::view).toList();
    }

    @Transactional
    public ProviderVerificationSummary selfSummary(UUID providerId, String remoteAddress) {
        UserAccount provider = users.findById(providerId)
                .filter(user -> user.getRole() == Role.PROVIDER)
                .orElseThrow(() -> new NotFoundException("Provider account not found."));
        List<VerificationDocumentView> uploaded = documents(providerId);
        audits.save(new AdminAuditRecord(providerId, "PROVIDER_DOCUMENT_METADATA_ACCESSED", "USER",
                providerId.toString(), null, "Provider viewed own verification documents", remoteAddress));
        var page = audits.findByEntityTypeIgnoreCaseAndEntityIdOrderByOccurredAtDesc(
                "USER", providerId.toString(), PageRequest.of(0, 100));
        var actorPage = audits.findByActorIdOrderByOccurredAtDesc(providerId, PageRequest.of(0, 100));
        var auditEntries = new LinkedHashMap<UUID, AdminAuditRecord>();
        page.getContent().forEach(item -> auditEntries.put(item.getId(), item));
        actorPage.getContent().forEach(item -> auditEntries.put(item.getId(), item));
        List<VerificationHistoryItem> history = auditEntries.values().stream()
                .filter(item -> item.getActionType().startsWith("PROVIDER_VERIFICATION_")
                        || item.getActionType().startsWith("PROVIDER_DOCUMENT"))
                .map(item -> new VerificationHistoryItem(item.getId(), item.getActionType(),
                        item.getPreviousValue(), item.getNewValue(), item.getOccurredAt()))
                .sorted(Comparator.comparing(VerificationHistoryItem::occurredAt).reversed())
                .toList();
        String status = switch (provider.getStatus()) {
            case ACTIVE -> "VERIFIED";
            case INACTIVE -> "REJECTED";
            case SUSPENDED, DELETED -> "SUSPENDED";
            case PENDING_VERIFICATION -> uploaded.isEmpty() ? "PENDING" : "UNDER_REVIEW";
        };
        String rejectionReason = history.stream()
                .filter(item -> item.actionType().equals("PROVIDER_VERIFICATION_REJECTED"))
                .findFirst().map(item -> {
                    String value = item.newValue();
                    return value != null && value.contains(":") ? value.substring(value.indexOf(':') + 1).trim() : value;
                }).orElse(null);
        return new ProviderVerificationSummary(status, rejectionReason, uploaded, history);
    }

    @Transactional(noRollbackFor = RuntimeException.class)
    public DocumentPreview providerPreview(UUID providerId, UUID documentId, String remoteAddress) {
        ProviderVerificationDocument doc = documents.findById(documentId)
                .filter(item -> item.getProviderId().equals(providerId))
                .orElseThrow(() -> new NotFoundException("Verification document not found."));
        audits.save(new AdminAuditRecord(providerId, "PROVIDER_DOCUMENT_ACCESSED", "PROVIDER_DOCUMENT",
                documentId.toString(), null, doc.getDocumentType(), remoteAddress));
        return new DocumentPreview(storage.download(doc.getStorageKey()), doc.getContentType(), doc.getOriginalFilename());
    }

    @Transactional
    public List<VerificationDocumentView> adminDocuments(UUID actorId, UUID providerId, String remoteAddress) {
        List<VerificationDocumentView> result = documents(providerId);
        result.forEach(doc -> audits.save(new AdminAuditRecord(actorId, "PROVIDER_DOCUMENT_METADATA_ACCESSED",
                "PROVIDER_DOCUMENT", doc.id().toString(), null, doc.documentType(), remoteAddress)));
        return result;
    }

    @Transactional(noRollbackFor = RuntimeException.class)
    public DocumentPreview preview(UUID actorId, UUID documentId, String remoteAddress) {
        ProviderVerificationDocument doc = documents.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Verification document not found."));
        audits.save(new AdminAuditRecord(actorId, "PROVIDER_DOCUMENT_ACCESSED", "PROVIDER_DOCUMENT",
                documentId.toString(), null, doc.getDocumentType(), remoteAddress));
        return new DocumentPreview(storage.download(doc.getStorageKey()), doc.getContentType(), doc.getOriginalFilename());
    }

    @Transactional
    public void requestAdditionalDocuments(UUID actorId, UUID providerId, String reason, String remoteAddress) {
        requireProvider(providerId);
        audits.save(new AdminAuditRecord(actorId, "PROVIDER_DOCUMENTS_REQUESTED", "USER", providerId.toString(),
                null, reason.trim(), remoteAddress));
    }

    private void requireProvider(UUID id) {
        if (users.findById(id).filter(user -> user.getRole() == Role.PROVIDER).isEmpty()) {
            throw new NotFoundException("Provider not found.");
        }
    }

    private VerificationDocumentView view(ProviderVerificationDocument doc) {
        return new VerificationDocumentView(doc.getId(), doc.getProviderId(), doc.getDocumentType(),
                doc.getOriginalFilename(), doc.getContentType(), doc.getUploadedAt());
    }

    public record UploadUrl(UUID documentId, String url, int expiresInSeconds) {}
    public record DocumentPreview(byte[] content, String contentType, String filename) {}
    public record VerificationHistoryItem(UUID id, String actionType, String previousValue, String newValue,
                                          java.time.Instant occurredAt) {}
    public record ProviderVerificationSummary(String status, String rejectionReason,
                                              List<VerificationDocumentView> documents,
                                              List<VerificationHistoryItem> history) {}
}
