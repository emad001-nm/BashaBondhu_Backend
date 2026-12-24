package com.bashabondhu.commission.domain;

import jakarta.persistence.*;import java.math.BigDecimal;import java.time.Instant;import java.util.UUID;
@Entity @Table(name="commission_ledger",indexes={@Index(name="uk_commission_payment",columnList="payment_id",unique=true),@Index(name="ix_commission_recorded",columnList="recorded_at"),@Index(name="ix_commission_provider_recorded",columnList="provider_id,recorded_at")})
public class CommissionLedgerEntry{
 @Id @GeneratedValue(strategy=GenerationType.UUID)private UUID id;
 @Column(name="payment_id",nullable=false,unique=true)private UUID paymentId;
 @Column(name="booking_id")private UUID bookingId;
 @Column(name="service_id",nullable=false)private UUID serviceId;
 @Column(name="provider_id",nullable=false)private UUID providerId;
 @Column(name="rule_id",nullable=false)private UUID ruleId;
 @Column(name="gross_amount",nullable=false,precision=12,scale=2)private BigDecimal grossAmount;
 @Column(name="commission_rate",nullable=false,precision=6,scale=3)private BigDecimal commissionRate;
 @Column(name="commission_amount",nullable=false,precision=12,scale=2)private BigDecimal commissionAmount;
 @Column(name="provider_earnings",nullable=false,precision=12,scale=2)private BigDecimal providerEarnings;
 @Column(nullable=false,length=3)private String currency;
 @Column(name="recorded_at",nullable=false,updatable=false)private Instant recordedAt;
 protected CommissionLedgerEntry(){}
 public CommissionLedgerEntry(UUID paymentId,UUID bookingId,UUID serviceId,UUID providerId,UUID ruleId,BigDecimal gross,BigDecimal rate,BigDecimal commission,BigDecimal providerEarnings,String currency,Instant recordedAt){this.paymentId=paymentId;this.bookingId=bookingId;this.serviceId=serviceId;this.providerId=providerId;this.ruleId=ruleId;grossAmount=gross;commissionRate=rate;commissionAmount=commission;this.providerEarnings=providerEarnings;this.currency=currency;this.recordedAt=recordedAt;}
 public UUID getId(){return id;}public UUID getPaymentId(){return paymentId;}public UUID getBookingId(){return bookingId;}public UUID getServiceId(){return serviceId;}public UUID getProviderId(){return providerId;}public UUID getRuleId(){return ruleId;}public BigDecimal getGrossAmount(){return grossAmount;}public BigDecimal getCommissionRate(){return commissionRate;}public BigDecimal getCommissionAmount(){return commissionAmount;}public BigDecimal getProviderEarnings(){return providerEarnings;}public String getCurrency(){return currency;}public Instant getRecordedAt(){return recordedAt;}
}
