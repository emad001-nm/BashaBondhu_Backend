package com.bashabondhu.support.persistence;

import com.bashabondhu.support.domain.SupportCategory;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface SupportCategoryRepository extends MongoRepository<SupportCategory, UUID> {
    List<SupportCategory> findAllByOrderByDisplayOrderAscNameAsc();
    boolean existsBySlugIgnoreCase(String slug);
}
