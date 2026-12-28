package com.bashabondhu.promotion.persistence;

import com.bashabondhu.promotion.domain.Promotion;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface PromotionRepository extends MongoRepository<Promotion, UUID> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);
    long countByActiveTrueAndStartsOnLessThanEqualAndExpiresOnGreaterThanEqual(LocalDate start, LocalDate end);
    List<Promotion> findByActiveTrueAndStartsOnLessThanEqualAndExpiresOnGreaterThanEqualOrderByExpiresOnAsc(LocalDate start, LocalDate end);
}
