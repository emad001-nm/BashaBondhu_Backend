package com.bashabondhu.quotation.persistence;

import com.bashabondhu.quotation.domain.Quotation;
import com.bashabondhu.quotation.domain.QuotationStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuotationRepository extends JpaRepository<Quotation, UUID>, JpaSpecificationExecutor<Quotation> {
    long countByStatus(QuotationStatus status);
    long countByStatusAndValidUntilBefore(QuotationStatus status, Instant time);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Quotation> findAllByStatusInAndValidUntilBefore(Collection<QuotationStatus> statuses, Instant time);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select quotation from Quotation quotation where quotation.id = :id")
    Optional<Quotation> findByIdForUpdate(@Param("id") UUID id);

    List<Quotation> findAllByProviderIdOrderByCreatedAtDesc(UUID providerId);
    List<Quotation> findAllByBookingIdOrderByCreatedAtAsc(UUID bookingId);
    boolean existsByBookingIdAndProviderIdAndStatusIn(UUID bookingId, UUID providerId, Collection<QuotationStatus> statuses);

    @Query(value = "select count(*) from quotations q join service_pricing_versions p on p.service_id=q.service_id "
            + "and p.effective_from=(select max(p2.effective_from) from service_pricing_versions p2 "
            + "where p2.service_id=q.service_id and p2.effective_from<=:today) where p.default_price>0 "
            + "and abs(q.amount-p.default_price)*100/p.default_price>:threshold", nativeQuery = true)
    long countSuspicious(@Param("today") LocalDate today, @Param("threshold") int threshold);
}
