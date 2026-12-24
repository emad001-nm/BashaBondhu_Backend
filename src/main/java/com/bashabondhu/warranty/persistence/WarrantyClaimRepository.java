package com.bashabondhu.warranty.persistence;
import com.bashabondhu.warranty.domain.*;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface WarrantyClaimRepository extends JpaRepository<WarrantyClaim,UUID>,JpaSpecificationExecutor<WarrantyClaim>{long countByStatus(WarrantyClaimStatus status);boolean existsByBookingIdAndCustomerId(UUID bookingId,UUID customerId);}
