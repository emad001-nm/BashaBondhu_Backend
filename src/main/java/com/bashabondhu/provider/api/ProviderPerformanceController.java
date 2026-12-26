package com.bashabondhu.provider.api;

import com.bashabondhu.booking.domain.*;
import com.bashabondhu.booking.persistence.*;
import com.bashabondhu.dispute.persistence.DisputeCaseRepository;
import com.bashabondhu.review.domain.ReviewVisibility;
import com.bashabondhu.review.persistence.CustomerReviewRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;
import java.util.*;

@RestController
@RequestMapping("/api/v1/provider/performance")
@PreAuthorize("hasRole('PROVIDER')")
public class ProviderPerformanceController {
    private final BookingRepository bookings;
    private final BookingStatusHistoryRepository history;
    private final CustomerReviewRepository reviews;
    private final DisputeCaseRepository disputes;
    public ProviderPerformanceController(BookingRepository bookings, BookingStatusHistoryRepository history,
            CustomerReviewRepository reviews, DisputeCaseRepository disputes) {
        this.bookings=bookings;this.history=history;this.reviews=reviews;this.disputes=disputes;
    }

    @GetMapping
    public Performance mine(@AuthenticationPrincipal UUID providerId) {
        List<Booking> all=bookings.findByProviderIdOrderByScheduledAtDesc(providerId);
        List<Booking> completed=all.stream().filter(b->Set.of(BookingStatus.COMPLETED,BookingStatus.CUSTOMER_CONFIRMED,BookingStatus.CLOSED).contains(b.getStatus())).toList();
        long received=all.size(),rejected=all.stream().filter(b->b.getStatus()==BookingStatus.REJECTED).count();
        long accepted=Math.max(0,received-rejected),cancelled=all.stream().filter(b->b.getStatus()==BookingStatus.CANCELLED).count();
        List<Booking> arrived=all.stream().filter(b->history.findByBookingIdOrderByOccurredAtDesc(b.getId()).stream().anyMatch(h->h.getNewStatus()==BookingStatus.ARRIVED)).toList();
        long onTime=arrived.stream().filter(b->history.findByBookingIdOrderByOccurredAtDesc(b.getId()).stream()
                .filter(h->h.getNewStatus()==BookingStatus.ARRIVED).findFirst()
                .map(h->!h.getOccurredAt().isAfter(b.getScheduledAt().plus(Duration.ofMinutes(15)))).orElse(false)).count();
        Map<UUID,Long> customerJobs=new HashMap<>();completed.forEach(b->customerJobs.merge(b.getCustomerId(),1L,Long::sum));
        long repeatCustomers=customerJobs.values().stream().filter(count->count>1).count();
        long complaints=disputes.findByProviderId(providerId).stream().filter(d->d.getKind().name().equals("COMPLAINT")).count();
        double rating=reviews.findByProviderIdAndVisibility(providerId, ReviewVisibility.PUBLISHED).stream().mapToInt(r->r.getRating()).average().orElse(0);
        return new Performance(received,completed.size(),percent(accepted,received),percent(cancelled,accepted),rating,
                percent(complaints,completed.size()),percent(onTime,arrived.size()),percent(repeatCustomers,customerJobs.size()),
                "Acceptance: non-rejected requests / received requests. Cancellation: cancelled / accepted requests. On-time: ARRIVED within scheduled time + 15 minutes. Repeat: customers with 2+ completed jobs / completed-job customers. Complaint: complaint cases / completed jobs.");
    }

    private double percent(long numerator,long denominator){return denominator==0?0:Math.round(numerator*10000.0/denominator)/100.0;}
    public record Performance(long totalReceivedJobs,long completedJobs,double acceptanceRatePercent,
            double cancellationRatePercent,double averageRating,double complaintRatePercent,
            double onTimeArrivalRatePercent,double repeatCustomerRatePercent,String formulaNotes){}
}
