package com.bashabondhu.booking.api;

public record BookingDashboardView(long total, long pending, long confirmed, long active, long completed,
        long cancelled, long disputed, long delayed) {}
