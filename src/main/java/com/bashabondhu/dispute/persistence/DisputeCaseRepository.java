package com.bashabondhu.dispute.persistence;
import com.bashabondhu.dispute.domain.*;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface DisputeCaseRepository extends JpaRepository<DisputeCase,UUID>,JpaSpecificationExecutor<DisputeCase>{long countByStatus(DisputeStatus status);java.util.List<DisputeCase> findByProviderId(UUID providerId);java.util.List<DisputeCase> findByBookingIdIn(java.util.Collection<UUID> bookingIds);}
