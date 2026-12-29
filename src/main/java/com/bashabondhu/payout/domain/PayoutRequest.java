package com.bashabondhu.payout.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "payout_requests")
@CompoundIndexes({
        @CompoundIndex(name = "ix_payout_provider_status", def = "{'provider_id': 1, 'status': 1}"),
        @CompoundIndex(name = "ix_payout_status_created", def = "{'status': 1, 'created_at': 1}")
})
public class PayoutRequest {
    @Id private UUID id;
    @Field("request_reference") @Indexed(unique = true) private String requestReference;
    @Field("provider_id") private UUID providerId;
    private BigDecimal amount;
    private String currency;
    @Field("payout_method") private String payoutMethod;
    @Field("account_holder") private String accountHolder;
    @Field("destination_masked") private String destinationMasked;
    private PayoutStatus status;
    @Field("information_status") private PayoutInformationStatus informationStatus;
    @Field("transfer_reference") private String transferReference;
    @Field("created_at") @Indexed(name = "ix_payout_created") private Instant createdAt;
    @Field("updated_at") private Instant updatedAt;
    @Version private Long version;

    protected PayoutRequest() {}

    public PayoutRequest(String reference, UUID providerId, BigDecimal amount, String currency,
                         String method, String holder, String masked) {
        if (reference == null || reference.isBlank() || providerId == null || amount == null || amount.signum() <= 0)
            throw new IllegalArgumentException("Payout reference, provider and a positive amount are required.");
        if (currency == null || !currency.matches("[A-Z]{3}"))
            throw new IllegalArgumentException("Payout currency must be a three-letter uppercase code.");
        if (method == null || method.isBlank() || holder == null || holder.isBlank() || masked == null || masked.isBlank())
            throw new IllegalArgumentException("Payout method and masked destination details are required.");
        this.id = UUID.randomUUID();
        this.requestReference = reference.trim();
        this.providerId = providerId;
        this.amount = amount;
        this.currency = currency;
        this.payoutMethod = method.trim();
        this.accountHolder = holder.trim();
        this.destinationMasked = masked.trim();
        this.status = PayoutStatus.REQUESTED;
        this.informationStatus = PayoutInformationStatus.UNVERIFIED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void transition(PayoutStatus next, String transfer) {
        this.status = next;
        if (transfer != null && !transfer.isBlank()) this.transferReference = transfer.trim();
        this.updatedAt = Instant.now();
    }

    public void verifyInformation(PayoutInformationStatus next) {
        this.informationStatus = next;
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getRequestReference() { return requestReference; }
    public UUID getProviderId() { return providerId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getPayoutMethod() { return payoutMethod; }
    public String getAccountHolder() { return accountHolder; }
    public String getDestinationMasked() { return destinationMasked; }
    public PayoutStatus getStatus() { return status; }
    public PayoutInformationStatus getInformationStatus() { return informationStatus; }
    public String getTransferReference() { return transferReference; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
