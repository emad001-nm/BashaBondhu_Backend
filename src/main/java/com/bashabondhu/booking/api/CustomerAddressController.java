package com.bashabondhu.booking.api;

import com.bashabondhu.booking.domain.AddressLabel;
import com.bashabondhu.booking.domain.CustomerAddress;
import com.bashabondhu.booking.persistence.CustomerAddressRepository;
import com.bashabondhu.common.exception.NotFoundException;
import com.bashabondhu.location.persistence.LocationRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customer/addresses")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerAddressController {
    private final CustomerAddressRepository addresses;
    private final LocationRepository locations;

    public CustomerAddressController(CustomerAddressRepository addresses, LocationRepository locations) {
        this.addresses = addresses;
        this.locations = locations;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<AddressView> list(@AuthenticationPrincipal UUID customerId) {
        return addresses.findByCustomerIdOrderByCreatedAtDesc(customerId).stream().map(this::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AddressView create(@AuthenticationPrincipal UUID customerId, @Valid @RequestBody SaveAddressRequest req) {
        locations.findById(req.locationId()).orElseThrow(() -> new NotFoundException("Selected location not found."));
        CustomerAddress saved = addresses.save(new CustomerAddress(
                customerId,
                req.label(),
                req.divisionId(),
                req.districtId(),
                req.upazilaId(),
                req.unionId(),
                req.areaId(),
                req.locationId(),
                req.houseNumber(),
                req.roadNumber(),
                req.postalCode(),
                req.directions(),
                req.formattedAddress()
        ));
        if (addresses.findByCustomerIdOrderByCreatedAtDesc(customerId).size() == 1) {
            saved.markDefault(true);
            saved = addresses.save(saved);
        }
        return view(saved);
    }

    @PutMapping("/{id}")
    @Transactional
    public AddressView update(@AuthenticationPrincipal UUID customerId, @PathVariable UUID id,
                              @Valid @RequestBody SaveAddressRequest req) {
        locations.findById(req.locationId()).orElseThrow(() -> new NotFoundException("Selected location not found."));
        CustomerAddress existing = addresses.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new NotFoundException("Address not found."));
        existing.update(req.label(), req.divisionId(), req.districtId(), req.upazilaId(), req.unionId(), req.areaId(),
                req.locationId(), req.houseNumber(), req.roadNumber(), req.postalCode(), req.directions(), req.formattedAddress());
        existing = addresses.save(existing);
        return view(existing);
    }

    @PatchMapping("/{id}/default")
    @Transactional
    public AddressView setDefault(@AuthenticationPrincipal UUID customerId, @PathVariable UUID id) {
        CustomerAddress selected = addresses.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new NotFoundException("Address not found."));
        List<CustomerAddress> all = addresses.findByCustomerIdOrderByCreatedAtDesc(customerId);
        all.forEach(address -> address.markDefault(address.getId().equals(id)));
        addresses.saveAll(all);
        selected.markDefault(true);
        return view(selected);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void remove(@AuthenticationPrincipal UUID customerId, @PathVariable UUID id) {
        CustomerAddress existing = addresses.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new NotFoundException("Address not found."));
        boolean removedDefault = existing.isDefaultAddress();
        addresses.delete(existing);
        if (removedDefault) addresses.findByCustomerIdOrderByCreatedAtDesc(customerId).stream().findFirst()
                .ifPresent(address -> {
                    address.markDefault(true);
                    addresses.save(address);
                });
    }

    private AddressView view(CustomerAddress a) {
        return new AddressView(a.getId(), a.getLabel(), a.getDivisionId(), a.getDistrictId(),
                a.getUpazilaId(), a.getUnionId(), a.getAreaId(), a.getLocationId(), a.getHouseNumber(),
                a.getRoadNumber(), a.getPostalCode(), a.getDirections(), a.getFormattedAddress(), a.isDefaultAddress(), a.getCreatedAt());
    }

    public record SaveAddressRequest(
            @NotNull AddressLabel label,
            UUID divisionId,
            UUID districtId,
            UUID upazilaId,
            UUID unionId,
            UUID areaId,
            @NotNull UUID locationId,
            @Size(max = 120) String houseNumber,
            @Size(max = 120) String roadNumber,
            @Size(max = 20) String postalCode,
            @Size(max = 400) String directions,
            @NotBlank @Size(max = 500) String formattedAddress
    ) {}

    public record AddressView(
            UUID id,
            AddressLabel label,
            UUID divisionId,
            UUID districtId,
            UUID upazilaId,
            UUID unionId,
            UUID areaId,
            UUID locationId,
            String houseNumber,
            String roadNumber,
            String postalCode,
            String directions,
            String formattedAddress,
            boolean defaultAddress,
            Instant createdAt
    ) {}
}
