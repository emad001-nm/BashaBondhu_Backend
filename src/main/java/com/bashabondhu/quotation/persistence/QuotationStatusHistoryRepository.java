package com.bashabondhu.quotation.persistence;

import com.bashabondhu.quotation.domain.QuotationStatusHistory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface QuotationStatusHistoryRepository extends MongoRepository<QuotationStatusHistory, UUID> {
    List<QuotationStatusHistory> findByQuotationIdOrderByOccurredAtDesc(UUID id);
}
