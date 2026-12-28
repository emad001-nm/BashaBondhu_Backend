package com.bashabondhu.commission.persistence;

import com.bashabondhu.commission.domain.CommissionLedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommissionLedgerRepository extends MongoRepository<CommissionLedgerEntry, UUID>, CommissionLedgerRepositoryCustom {
    Optional<CommissionLedgerEntry> findByPaymentId(UUID paymentId);
    List<CommissionLedgerEntry> findAllByProviderIdOrderByRecordedAtDesc(UUID providerId);
    long countByCurrencyAndRecordedAtGreaterThanEqualAndRecordedAtLessThan(String currency, Instant from, Instant to);
    Page<CommissionLedgerEntry> findAllByCurrencyAndRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtDesc(
            String currency, Instant from, Instant to, Pageable pageable);
}
