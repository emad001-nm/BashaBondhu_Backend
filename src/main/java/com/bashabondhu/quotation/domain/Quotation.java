package com.bashabondhu.quotation.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="quotations", indexes={@Index(name="ix_quotation_reference",columnList="quotation_reference",unique=true),@Index(name="ix_quotation_status_expiry",columnList="status,valid_until"),@Index(name="ix_quotation_service_created",columnList="service_id,created_at")})
public class Quotation {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="quotation_reference",nullable=false,unique=true,length=32) private String reference;
    @Column(name="customer_id",nullable=false) private UUID customerId;
    @Column(name="provider_id",nullable=false) private UUID providerId;
    @Column(name="service_id",nullable=false) private UUID serviceId;
    @Column(name="location_id") private UUID locationId;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private QuotationStatus status;
    @Column(name="valid_until",nullable=false) private Instant validUntil;
    @Column(name="complaint_summary",length=1000) private String complaintSummary;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;
    protected Quotation() {}
    public Quotation(String reference,UUID customerId,UUID providerId,UUID serviceId,UUID locationId,BigDecimal amount,Instant validUntil,String complaintSummary){this.reference=reference;this.customerId=customerId;this.providerId=providerId;this.serviceId=serviceId;this.locationId=locationId;this.amount=amount;this.validUntil=validUntil;this.complaintSummary=complaintSummary;this.status=QuotationStatus.SENT;}
    public void adminUpdate(QuotationStatus next){status=next;}
    @PrePersist void create(){createdAt=Instant.now();updatedAt=createdAt;} @PreUpdate void update(){updatedAt=Instant.now();}
    public UUID getId(){return id;} public String getReference(){return reference;} public UUID getCustomerId(){return customerId;} public UUID getProviderId(){return providerId;} public UUID getServiceId(){return serviceId;} public UUID getLocationId(){return locationId;} public BigDecimal getAmount(){return amount;} public QuotationStatus getStatus(){return status;} public Instant getValidUntil(){return validUntil;} public String getComplaintSummary(){return complaintSummary;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
