package com.bashabondhu.refund.persistence;

import com.bashabondhu.refund.domain.RefundRequest;
import com.bashabondhu.refund.domain.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Set;
import java.util.UUID;

public interface RefundRequestRepositoryCustom {
    Page<RefundRequest> search(String query, Set<UUID> userIds, RefundStatus status, Pageable pageable);
}
