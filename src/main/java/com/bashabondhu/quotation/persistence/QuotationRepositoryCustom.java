package com.bashabondhu.quotation.persistence;

import com.bashabondhu.quotation.domain.Quotation;
import com.bashabondhu.quotation.domain.QuotationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface QuotationRepositoryCustom {
    Optional<Quotation> findByIdForUpdate(UUID id);
    long countSuspicious(LocalDate today, int threshold);
    long countWithComplaints();
    Page<Quotation> search(String term, Set<UUID> matchingBookingIds, QuotationStatus status,
                           boolean expiredOnly, boolean complaintsOnly, Instant now, Pageable pageable);
    List<Quotation> searchAll(String term, Set<UUID> matchingBookingIds, QuotationStatus status,
                              boolean expiredOnly, boolean complaintsOnly, Instant now);
}
