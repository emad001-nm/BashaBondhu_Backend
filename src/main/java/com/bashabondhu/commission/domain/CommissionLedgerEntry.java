package com.bashabondhu.commission.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "commission_ledger")
@CompoundIndex(name = "ix_commission_provider_recorded", def = "{'provider_id': 1, 'recorded_at': 1}")
public class CommissionLedgerEntry {
    @Id private UUID id;
    @Field("payment_id") @Indexed(name = "uk_commission_payment", unique = true) private UUID paymentId;
    @Field("booking_id") private UUID bookingId;
    @Field("service_id") private UUID serviceId;
    @Field("provider_id") private UUID providerId;
    @Field("rule_id") private UUID ruleId;
    @Field("gross_amount") private BigDecimal grossAmount;
    @Field("commission_rate") private BigDecimal commissionRate;
    @Field("commission_amount") private BigDecimal commissionAmount;
    @Field("provider_earnings") private BigDecimal providerEarnings;
    private String currency;
    @Field("recorded_at") @Indexed(name = "ix_commission_recorded") private Instant recordedAt;

    protected CommissionLedgerEntry() {}

    public CommissionLedgerEntry(UUID paymentId, UUID bookingId, UUID serviceId, UUID providerId, UUID ruleId,
                                 BigDecimal gross, BigDecimal rate, BigDecimal commission,
                                 BigDecimal providerEarnings, String currency, Instant recordedAt) {
        this.id = UUID.randomUUID();
        this.paymentId = paymentId;
        this.bookingId = bookingId;
        this.serviceId = serviceId;
        this.providerId = providerId;
        this.ruleId = ruleId;
        this.grossAmount = gross;
        this.commissionRate = rate;
        this.commissionAmount = commission;
        this.providerEarnings = providerEarnings;
        this.currency = currency;
        this.recordedAt = recordedAt == null ? Instant.now() : recordedAt;
    }

    public UUID getId() { return id; }
    public UUID getPaymentId() { return paymentId; }
    public UUID getBookingId() { return bookingId; }
    public UUID getServiceId() { return serviceId; }
    public UUID getProviderId() { return providerId; }
    public UUID getRuleId() { return ruleId; }
    public BigDecimal getGrossAmount() { return grossAmount; }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public BigDecimal getCommissionAmount() { return commissionAmount; }
    public BigDecimal getProviderEarnings() { return providerEarnings; }
    public String getCurrency() { return currency; }
    public Instant getRecordedAt() { return recordedAt; }
}
