package com.bashabondhu.payout.persistence;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.UUID;
import com.bashabondhu.payout.domain.PayoutStatus;

public interface PayoutRepositoryCustom {
    BigDecimal sumForProvider(UUID providerId, String currency, Collection<PayoutStatus> statuses);
}
