package com.bashabondhu.dispute.persistence;
import com.bashabondhu.dispute.domain.*;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface DisputeCaseRepository extends JpaRepository<DisputeCase,UUID>,JpaSpecificationExecutor<DisputeCase>{long countByStatus(DisputeStatus status);}
