package com.bashabondhu.quotation.persistence;
import com.bashabondhu.quotation.domain.QuotationPolicy;import org.springframework.data.jpa.repository.JpaRepository;
public interface QuotationPolicyRepository extends JpaRepository<QuotationPolicy,Integer>{}
