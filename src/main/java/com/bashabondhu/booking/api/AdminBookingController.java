package com.bashabondhu.booking.api;

import com.bashabondhu.booking.application.BookingManagementService;
import com.bashabondhu.booking.application.BookingEvidenceService;
import com.bashabondhu.booking.api.BookingEvidenceView;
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
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ContentDisposition;
import org.springframework.http.ResponseEntity;

@Validated
@RestController
@RequestMapping("/api/v1/admin/bookings")
@PreAuthorize("hasRole('ADMIN') or hasAnyAuthority('PERM_BOOKING_VIEW','PERM_BOOKING_MANAGE')")
public class AdminBookingController {
    private final BookingManagementService bookings;
    private final BookingEvidenceService evidence;
    public AdminBookingController(BookingManagementService bookings, BookingEvidenceService evidence) { this.bookings = bookings; this.evidence = evidence; }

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

    @GetMapping("/{id}/evidence")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_VIEW')")
    public List<BookingEvidenceView> evidence(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        return evidence.adminList(actorId, id, httpRequest.getRemoteAddr());
    }

    @GetMapping("/evidence/{evidenceId}/preview")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_VIEW')")
    public ResponseEntity<byte[]> previewEvidence(@AuthenticationPrincipal UUID actorId, @PathVariable UUID evidenceId,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        var file = evidence.previewAdmin(actorId, evidenceId, httpRequest.getRemoteAddr());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(file.filename()).build().toString())
                .body(file.content());
    }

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
    @CacheEvict(cacheNames = {"admin-overview", "public-service-catalog", "public-service-details", "public-featured-providers", "public-provider-search", "public-provider-card", "public-provider-profile"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_BOOKING_MANAGE')")
    public BookingView overrideStatus(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id,
            @Valid @RequestBody BookingStatusOverrideRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        return bookings.overrideStatus(actorId, id, request, httpRequest.getRemoteAddr());
    }
}
