package com.bashabondhu.payout.domain;

import jakarta.persistence.*;import java.math.BigDecimal;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="payout_requests",indexes={@Index(name="ix_payout_provider_status",columnList="provider_id,status"),@Index(name="ix_payout_status_created",columnList="status,created_at")})
public class PayoutRequest{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="request_reference",nullable=false,unique=true,length=40)private String requestReference;
 @Column(name="provider_id",nullable=false)private UUID providerId;
 @Column(nullable=false,precision=12,scale=2)private BigDecimal amount;
 @Column(nullable=false,length=3)private String currency;
 @Column(name="payout_method",nullable=false,length=32)private String payoutMethod;
 @Column(name="account_holder",nullable=false,length=120)private String accountHolder;
 @Column(name="destination_masked",nullable=false,length=80)private String destinationMasked;
 @Enumerated(EnumType.STRING)@Column(nullable=false,length=20)private PayoutStatus status;
 @Enumerated(EnumType.STRING)@Column(name="information_status",nullable=false,length=20)private PayoutInformationStatus informationStatus;
 @Column(name="transfer_reference",length=120)private String transferReference;
 @Column(name="created_at",nullable=false,updatable=false)private Instant createdAt;
 @Column(name="updated_at",nullable=false)private Instant updatedAt;
 @Version private long version;
 protected PayoutRequest(){}
 public PayoutRequest(String reference,UUID providerId,BigDecimal amount,String currency,String method,String holder,String masked){if(reference==null||reference.isBlank()||providerId==null||amount==null||amount.signum()<=0)throw new IllegalArgumentException("Payout reference, provider and a positive amount are required.");if(currency==null||!currency.matches("[A-Z]{3}"))throw new IllegalArgumentException("Payout currency must be a three-letter uppercase code.");if(method==null||method.isBlank()||holder==null||holder.isBlank()||masked==null||masked.isBlank())throw new IllegalArgumentException("Payout method and masked destination details are required.");requestReference=reference.trim();this.providerId=providerId;this.amount=amount;this.currency=currency;this.payoutMethod=method.trim();accountHolder=holder.trim();destinationMasked=masked.trim();status=PayoutStatus.REQUESTED;informationStatus=PayoutInformationStatus.UNVERIFIED;}
 public void transition(PayoutStatus next,String transfer){status=next;if(transfer!=null&&!transfer.isBlank())transferReference=transfer.trim();}
 public void verifyInformation(PayoutInformationStatus next){informationStatus=next;}
 @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;}@PreUpdate void update(){updatedAt=Instant.now();}
 public UUID getId(){return id;}public String getRequestReference(){return requestReference;}public UUID getProviderId(){return providerId;}public BigDecimal getAmount(){return amount;}public String getCurrency(){return currency;}public String getPayoutMethod(){return payoutMethod;}public String getAccountHolder(){return accountHolder;}public String getDestinationMasked(){return destinationMasked;}public PayoutStatus getStatus(){return status;}public PayoutInformationStatus getInformationStatus(){return informationStatus;}public String getTransferReference(){return transferReference;}public Instant getCreatedAt(){return createdAt;}public Instant getUpdatedAt(){return updatedAt;}
}
