package com.bashabondhu.location.api;

import com.bashabondhu.location.application.LocationManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/locations")
@PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_LOCATION_MANAGE')")
public class LocationManagementController {
    private final LocationManagementService locations;
    public LocationManagementController(LocationManagementService locations) { this.locations = locations; }

    @GetMapping public List<LocationView> list() { return locations.list(); }
    @GetMapping("/children") public List<LocationView> children(@RequestParam(required = false) UUID parentId) { return locations.children(parentId); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public LocationView create(@AuthenticationPrincipal UUID actorId, @Valid @RequestBody LocationRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return locations.create(actorId, request, http.getRemoteAddr());
    }
    @PutMapping("/{id}")
    public LocationView update(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id, @Valid @RequestBody LocationRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return locations.update(actorId, id, request, http.getRemoteAddr());
    }
    @PatchMapping("/{id}/status")
    public LocationView status(@AuthenticationPrincipal UUID actorId, @PathVariable UUID id, @Valid @RequestBody StatusRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return locations.changeStatus(actorId, id, request.active(), request.reason(), http.getRemoteAddr());
    }
    @PostMapping("/import") @ResponseStatus(HttpStatus.CREATED)
    public ImportResult importRows(@AuthenticationPrincipal UUID actorId, @Valid @RequestBody LocationImportRequest request, jakarta.servlet.http.HttpServletRequest http) {
        return new ImportResult(locations.importRows(actorId, request, http.getRemoteAddr()));
    }
    public record StatusRequest(boolean active, @NotBlank @Size(max = 500) String reason) {}
    public record ImportResult(int imported) {}
}
