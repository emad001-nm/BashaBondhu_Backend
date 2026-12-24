package com.bashabondhu.booking.api;

import com.bashabondhu.booking.application.BookingManagementService;
import com.bashabondhu.booking.domain.BookingStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin/bookings")
@PreAuthorize("hasRole('ADMIN') or hasAnyAuthority('PERM_BOOKING_VIEW','PERM_BOOKING_MANAGE')")
public class AdminBookingController {
    private final BookingManagementService bookings;
    public AdminBookingController(BookingManagementService bookings) { this.bookings = bookings; }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_VIEW')")
    public BookingDashboardView summary() { return bookings.dashboard(); }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_VIEW')")
    public Page<BookingView> list(@RequestParam(required = false) String reference,
            @RequestParam(required = false) String customer,
            @RequestParam(required = false) String provider,
            @RequestParam(required = false) UUID locationId,
            @RequestParam(required = false) UUID serviceId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "false") boolean delayed,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return bookings.list(reference, customer, provider, locationId, serviceId, status, delayed,
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("scheduledAt"), Sort.Order.desc("createdAt"))));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_VIEW')")
    public BookingView detail(@PathVariable UUID id) { return bookings.detail(id); }

    @GetMapping("/{id}/status-history")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_VIEW')")
    public List<BookingStatusHistoryView> history(@PathVariable UUID id) { return bookings.history(id); }

    @GetMapping("/{id}/notes")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_VIEW')")
    public List<BookingAdminNoteView> notes(@PathVariable UUID id) { return bookings.notes(id); }

    @PostMapping("/{id}/notes")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_MANAGE')")
    public BookingAdminNoteView addNote(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
            @Valid @RequestBody BookingAdminNoteRequest request, jakarta.servlet.http.HttpServletRequest httpRequest) {
        return bookings.addNote(actorId, id, request, httpRequest.getRemoteAddr());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_MANAGE')")
    public BookingView overrideStatus(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
            @Valid @RequestBody BookingStatusOverrideRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        return bookings.overrideStatus(actorId, id, request, httpRequest.getRemoteAddr());
    }
}
