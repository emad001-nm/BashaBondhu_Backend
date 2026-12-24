package com.bashabondhu.quotation.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="quotation_status_history",indexes=@Index(name="ix_quotation_history_time",columnList="quotation_id,occurred_at"))
public class QuotationStatusHistory {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="quotation_id",nullable=false) private UUID quotationId;
    @Enumerated(EnumType.STRING) @Column(name="previous_status",length=20) private QuotationStatus previousStatus;
    @Enumerated(EnumType.STRING) @Column(name="new_status",nullable=false,length=20) private QuotationStatus newStatus;
    @Column(nullable=false,length=500) private String reason;
    @Column(name="changed_by",nullable=false) private UUID changedBy;
    @Column(nullable=false) private Instant occurredAt;
    protected QuotationStatusHistory(){}
    public QuotationStatusHistory(UUID id,QuotationStatus previous,QuotationStatus next,String reason,UUID actor){quotationId=id;previousStatus=previous;newStatus=next;this.reason=reason;changedBy=actor;occurredAt=Instant.now();}
    public UUID getId(){return id;} public UUID getQuotationId(){return quotationId;} public QuotationStatus getPreviousStatus(){return previousStatus;} public QuotationStatus getNewStatus(){return newStatus;} public String getReason(){return reason;} public UUID getChangedBy(){return changedBy;} public Instant getOccurredAt(){return occurredAt;}
}
