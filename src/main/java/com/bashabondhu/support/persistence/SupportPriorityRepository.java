package com.bashabondhu.support.persistence;

import com.bashabondhu.support.domain.SupportPriority;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface SupportPriorityRepository extends MongoRepository<SupportPriority, UUID> {
    List<SupportPriority> findAllByOrderBySortOrderAscNameAsc();
    boolean existsByCodeIgnoreCase(String code);
}
