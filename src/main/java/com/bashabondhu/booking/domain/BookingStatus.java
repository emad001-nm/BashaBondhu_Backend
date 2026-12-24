package com.bashabondhu.booking.domain;

public enum BookingStatus {
    PENDING, CONFIRMED, PROVIDER_ASSIGNED, PROVIDER_ON_THE_WAY, ARRIVED, IN_PROGRESS,
    COMPLETED, CUSTOMER_CONFIRMED, CLOSED, CANCELLED, REJECTED, EXPIRED, DISPUTED,
    /** Retained for rows created by the earlier booking lifecycle. */
    ACTIVE
}
