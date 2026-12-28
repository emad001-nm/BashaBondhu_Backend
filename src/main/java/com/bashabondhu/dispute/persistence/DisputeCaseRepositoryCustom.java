package com.bashabondhu.dispute.persistence;

import com.bashabondhu.dispute.domain.DisputeCase;
import com.bashabondhu.dispute.domain.DisputeKind;
import com.bashabondhu.dispute.domain.DisputeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DisputeCaseRepositoryCustom {
    Page<DisputeCase> search(String query, DisputeStatus status, DisputeKind kind, Pageable pageable);
}
