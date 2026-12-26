package com.bashabondhu.payment.domain;
public enum PaymentStatus {
    UNPAID, PENDING, PAID, FAILED, REFUND_PENDING, PARTIALLY_REFUNDED, REFUNDED,
    /** SUCCEEDED is kept for existing transaction records; API views present it as PAID. */
    SUCCEEDED, CANCELLED
}
