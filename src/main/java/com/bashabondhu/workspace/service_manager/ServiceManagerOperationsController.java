package com.bashabondhu.workspace.service_manager;

import com.bashabondhu.auth.domain.AccountStatus;
import com.bashabondhu.booking.api.BookingAdminNoteRequest;
import com.bashabondhu.booking.api.BookingAdminNoteView;
import com.bashabondhu.booking.domain.BookingStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static com.bashabondhu.workspace.service_manager.ServiceManagerOperationsViews.*;

@Validated
@RestController
@RequestMapping("/api/v1/service-manager")
@PreAuthorize("hasRole('SERVICE_MANAGER')")
public class ServiceManagerOperationsController {
    private final ServiceManagerOperationsService operations;
    private final com.bashabondhu.booking.application.BookingManagementService bookingManagement;

    public ServiceManagerOperationsController(ServiceManagerOperationsService operations,
            com.bashabondhu.booking.application.BookingManagementService bookingManagement) {
        this.operations = operations;
        this.bookingManagement = bookingManagement;
    }

    @GetMapping("/bookings")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_BOOKING_VIEW')")
    public Page<BookingRow> bookings(@AuthenticationPrincipal UUID managerId,
            @RequestParam(required = false) String reference, @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to, @RequestParam(required = false) String category,
            @RequestParam(required = false) UUID providerId, @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Boolean delayed, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (from != null && to != null && to.isBefore(from)) throw new IllegalArgumentException("End date must not be before start date.");
        return operations.bookings(managerId, reference, from, to, category, providerId, status, delayed,
                PageRequest.of(page, size, Sort.by(Sort.Order.desc("scheduledAt"), Sort.Order.desc("createdAt"))));
    }

    @GetMapping("/bookings/{id}")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_BOOKING_VIEW')")
    public BookingRow bookingDetail(@AuthenticationPrincipal UUID managerId, @PathVariable UUID id) {
        return operations.bookingDetail(managerId, id);
    }

    @GetMapping("/bookings/{id}/notes")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_BOOKING_VIEW')")
    public List<BookingAdminNoteView> bookingNotes(@AuthenticationPrincipal UUID managerId, @PathVariable UUID id) {
        operations.bookingDetail(managerId, id);
        return bookingManagement.notes(id);
    }

    @PostMapping("/bookings/{id}/notes")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_BOOKING_MANAGE')")
    public BookingAdminNoteView addBookingNote(@AuthenticationPrincipal UUID managerId, @PathVariable UUID id,
            @Valid @RequestBody BookingAdminNoteRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return operations.addBookingNote(managerId, id, request, http.getRemoteAddr());
    }

    @PostMapping("/bookings/{id}/escalations")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_MANAGER_BOOKING_ESCALATE')")
    public void escalateBooking(@AuthenticationPrincipal UUID managerId, @PathVariable UUID id,
            @Valid @RequestBody ReasonRequest request, jakarta.servlet.http.HttpServletRequest http) {
        operations.escalateBooking(managerId, id, request.reason(), http.getRemoteAddr());
    }

    @GetMapping("/providers")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_PROVIDER_VIEW')")
    public Page<ProviderRow> providers(@AuthenticationPrincipal UUID managerId,
            @RequestParam(required = false) String q, @RequestParam(required = false) AccountStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return operations.providers(managerId, q, status, PageRequest.of(page, size));
    }

    @PostMapping("/providers/{id}/verification-recommendations")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_MANAGER_PROVIDER_REVIEW_RECOMMEND')")
    public void recommendProviderReview(@AuthenticationPrincipal UUID managerId, @PathVariable UUID id,
            @Valid @RequestBody ReasonRequest request, jakarta.servlet.http.HttpServletRequest http) {
        operations.recommendProviderReview(managerId, id, request.reason(), http.getRemoteAddr());
    }

    @PostMapping("/providers/{id}/misconduct-escalations")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_MANAGER_PROVIDER_MISCONDUCT_ESCALATE')")
    public void escalateProviderMisconduct(@AuthenticationPrincipal UUID managerId, @PathVariable UUID id,
            @Valid @RequestBody ReasonRequest request, jakarta.servlet.http.HttpServletRequest http) {
        operations.escalateProviderMisconduct(managerId, id, request.reason(), http.getRemoteAddr());
    }

    @GetMapping("/customers")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_CUSTOMER_VIEW')")
    public Page<CustomerRow> customers(@AuthenticationPrincipal UUID managerId,
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return operations.customers(managerId, q, PageRequest.of(page, size));
    }

    @PostMapping("/customers/{id}/abuse-escalations")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_MANAGER_CUSTOMER_ABUSE_ESCALATE')")
    public void escalateCustomerPattern(@AuthenticationPrincipal UUID managerId, @PathVariable UUID id,
            @Valid @RequestBody ReasonRequest request, jakarta.servlet.http.HttpServletRequest http) {
        operations.escalateCustomerPattern(managerId, id, request.reason(), http.getRemoteAddr());
    }

    @GetMapping("/catalog/categories")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_MANAGER_SERVICE_VIEW')")
    public List<CategoryRow> categories(@AuthenticationPrincipal UUID managerId) {
        return operations.categories(managerId);
    }

    @GetMapping("/catalog/services")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_MANAGER_SERVICE_VIEW')")
    public Page<ServiceRow> services(@AuthenticationPrincipal UUID managerId,
            @RequestParam(required = false) String category, @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return operations.services(managerId, category, q, PageRequest.of(page, size, Sort.by("name").ascending()));
    }

    @PutMapping("/catalog/services/{id}/description")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_MANAGER_SERVICE_DESCRIPTION_UPDATE')")
    public ServiceRow updateDescription(@AuthenticationPrincipal UUID managerId, @PathVariable UUID id,
            @Valid @RequestBody DescriptionRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return operations.updateServiceDescription(managerId, id, request.description(), http.getRemoteAddr());
    }

    @PostMapping("/catalog/service-suggestions")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_MANAGER_SERVICE_SUGGEST')")
    public void suggestService(@AuthenticationPrincipal UUID managerId, @Valid @RequestBody ServiceSuggestionRequest request,
            jakarta.servlet.http.HttpServletRequest http) {
        operations.suggestService(managerId, request.categorySlug(), request.name(), request.description(), http.getRemoteAddr());
    }

    @PostMapping("/catalog/services/{id}/activation-request")
    @PreAuthorize("hasRole('SERVICE_MANAGER') and hasAuthority('PERM_MANAGER_SERVICE_ACTIVATION_REQUEST')")
    public void requestActivation(@AuthenticationPrincipal UUID managerId, @PathVariable UUID id,
            @Valid @RequestBody ActivationRequest request, jakarta.servlet.http.HttpServletRequest http) {
        operations.requestServiceActivation(managerId, id, request.reason(), http.getRemoteAddr());
    }

    public record ReasonRequest(@NotBlank @Size(max = 1000) String reason) {}
    public record DescriptionRequest(@NotBlank @Size(max = 2000) String description) {}
    public record ServiceSuggestionRequest(@NotBlank @Size(max = 80) String categorySlug,
            @NotBlank @Size(max = 120) String name, @NotBlank @Size(max = 2000) String description) {}
    public record ActivationRequest(@NotBlank @Size(max = 500) String reason) {}
}
