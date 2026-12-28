package com.bashabondhu.warranty.persistence;

import com.bashabondhu.warranty.domain.WarrantyClaim;
import com.bashabondhu.warranty.domain.WarrantyClaimStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.UUID;

public interface WarrantyClaimRepository extends MongoRepository<WarrantyClaim, UUID> {
    long countByStatus(WarrantyClaimStatus status);
    boolean existsByBookingIdAndCustomerId(UUID bookingId, UUID customerId);
}
