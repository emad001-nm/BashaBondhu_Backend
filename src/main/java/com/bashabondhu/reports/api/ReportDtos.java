package com.bashabondhu.reports.api;
import java.math.BigDecimal;import java.time.LocalDate;import java.util.*;
public final class ReportDtos{private ReportDtos(){}
 public record Snapshot(LocalDate fromDate,LocalDate toDate,UUID locationId,UUID serviceId,Users users,Bookings bookings,Finance finance,List<Trend> userGrowth,List<Breakdown> categories,List<Breakdown> subcategories,List<Breakdown> districts,List<Breakdown> divisions,List<Breakdown> providers,List<String> unservedLocations,List<Option> locations,List<Option> services){}
 public record Users(long customerRegistrations,long providerRegistrations,long activeUsers,long suspendedUsers,long totalRegistrations){}
 public record Bookings(long total,long completed,long cancelled,long conversionPercent,long averageCompletionMinutes){}
 public record Finance(BigDecimal grossBookingValue,BigDecimal completedServiceRevenue,BigDecimal commissionRevenue,BigDecimal refunds,BigDecimal providerPayouts,long paymentFailures,String currency){}
 public record Trend(String label,long customers,long providers){}
 public record Breakdown(String id,String label,long count,BigDecimal amount,BigDecimal averageRating,long cancellationPercent,long complaintPercent){}
 public record Option(UUID id,String name){}
}
