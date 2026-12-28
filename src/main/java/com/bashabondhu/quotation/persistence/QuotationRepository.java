package com.bashabondhu.quotation.persistence;

import com.bashabondhu.quotation.domain.Quotation;
import com.bashabondhu.quotation.domain.QuotationStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface QuotationRepository extends MongoRepository<Quotation, UUID>, QuotationRepositoryCustom {
    long countByStatus(QuotationStatus status);
    long countByStatusAndValidUntilBefore(QuotationStatus status, Instant time);
    List<Quotation> findAllByStatusInAndValidUntilBefore(Collection<QuotationStatus> statuses, Instant time);
    List<Quotation> findAllByLocationIdInAndServiceIdIn(Collection<UUID> locationIds, Collection<UUID> serviceIds);
    List<Quotation> findAllByProviderIdOrderByCreatedAtDesc(UUID providerId);
    List<Quotation> findAllByBookingIdOrderByCreatedAtAsc(UUID bookingId);
    boolean existsByBookingIdAndProviderIdAndStatusIn(UUID bookingId, UUID providerId, Collection<QuotationStatus> statuses);
}
