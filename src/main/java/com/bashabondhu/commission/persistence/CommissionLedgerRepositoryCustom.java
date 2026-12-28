package com.bashabondhu.commission.persistence;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface CommissionLedgerRepositoryCustom {
    BigDecimal sumGross(String currency, Instant from, Instant to);
    BigDecimal sumCommission(String currency, Instant from, Instant to);
    BigDecimal sumProviderEarnings(String currency, Instant from, Instant to);
    BigDecimal providerEarnings(UUID providerId, String currency);
}
