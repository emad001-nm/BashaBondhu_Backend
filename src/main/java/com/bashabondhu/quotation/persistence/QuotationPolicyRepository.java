package com.bashabondhu.quotation.persistence;

import com.bashabondhu.quotation.domain.QuotationPolicy;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface QuotationPolicyRepository extends MongoRepository<QuotationPolicy, Integer> {
}
