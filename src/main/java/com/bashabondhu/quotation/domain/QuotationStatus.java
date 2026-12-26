package com.bashabondhu.quotation.domain;

public enum QuotationStatus {
    DRAFT, SUBMITTED, ACCEPTED, REJECTED, EXPIRED, WITHDRAWN,
    /** Legacy values retained so records created by the earlier admin slice still load. */
    SENT, DECLINED, DISPUTED
}
