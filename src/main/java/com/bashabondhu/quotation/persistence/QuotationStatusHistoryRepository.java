package com.bashabondhu.quotation.persistence;
import com.bashabondhu.quotation.domain.QuotationStatusHistory;import java.util.List;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;
public interface QuotationStatusHistoryRepository extends JpaRepository<QuotationStatusHistory,UUID>{List<QuotationStatusHistory> findByQuotationIdOrderByOccurredAtDesc(UUID id);}
