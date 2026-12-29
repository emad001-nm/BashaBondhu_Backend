package com.bashabondhu.commission.persistence;

import com.bashabondhu.commission.domain.CommissionLedgerEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CommissionLedgerRepository extends MongoRepository<CommissionLedgerEntry, UUID>, CommissionLedgerRepositoryCustom {
    Optional<CommissionLedgerEntry> findByPaymentId(UUID paymentId);
    List<CommissionLedgerEntry> findAllByProviderIdOrderByRecordedAtDesc(UUID providerId);
    @Query("{ 'recorded_at': { '$gte': ?0, '$lt': ?1 } }")
    List<CommissionLedgerEntry> findByRecordedAtGreaterThanEqualAndRecordedAtLessThan(Instant from, Instant to);
    @Query(value = "{ 'currency': ?0, 'recorded_at': { '$gte': ?1, '$lt': ?2 } }", count = true)
    long countByCurrencyAndRecordedAtGreaterThanEqualAndRecordedAtLessThan(String currency, Instant from, Instant to);
    @Query(value = "{ 'currency': ?0, 'recorded_at': { '$gte': ?1, '$lt': ?2 } }", sort = "{ 'recorded_at': -1 }")
    Page<CommissionLedgerEntry> findAllByCurrencyAndRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtDesc(
            String currency, Instant from, Instant to, Pageable pageable);
}
