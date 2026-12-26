package com.bashabondhu.booking.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customer_addresses", indexes = {
        @Index(name = "ix_customer_addresses_customer", columnList = "customer_id, created_at")
})
public class CustomerAddress {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AddressLabel label;

    @Column(name = "division_id")
    private UUID divisionId;

    @Column(name = "district_id")
    private UUID districtId;

    @Column(name = "upazila_id")
    private UUID upazilaId;

    @Column(name = "area_id")
    private UUID areaId;

    @Column(name = "location_id", nullable = false)
    private UUID locationId;

    @Column(name = "house_number", length = 120)
    private String houseNumber;

    @Column(name = "road_number", length = 120)
    private String roadNumber;

    @Column(name = "postal_code", length = 20)
    private String postalCode;

    @Column(name = "directions", length = 400)
    private String directions;

    @Column(name = "formatted_address", nullable = false, length = 500)
    private String formattedAddress;

    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CustomerAddress() {}

    public CustomerAddress(UUID customerId, AddressLabel label, UUID divisionId, UUID districtId,
                           UUID upazilaId, UUID areaId, UUID locationId, String houseNumber,
                           String roadNumber, String postalCode, String directions, String formattedAddress) {
        this.customerId = customerId;
        this.label = label == null ? AddressLabel.HOME : label;
        this.divisionId = divisionId;
        this.districtId = districtId;
        this.upazilaId = upazilaId;
        this.areaId = areaId;
        this.locationId = locationId;
        this.houseNumber = clean(houseNumber);
        this.roadNumber = clean(roadNumber);
        this.postalCode = clean(postalCode);
        this.directions = clean(directions);
        this.formattedAddress = formattedAddress.trim();
    }

    @PrePersist void onCreate() { createdAt = Instant.now(); }
    private static String clean(String v) { return v == null || v.isBlank() ? null : v.trim(); }

    public void update(AddressLabel label, UUID divisionId, UUID districtId, UUID upazilaId, UUID areaId,
                       UUID locationId, String houseNumber, String roadNumber, String postalCode,
                       String directions, String formattedAddress) {
        this.label = label == null ? AddressLabel.HOME : label;
        this.divisionId = divisionId;
        this.districtId = districtId;
        this.upazilaId = upazilaId;
        this.areaId = areaId;
        this.locationId = locationId;
        this.houseNumber = clean(houseNumber);
        this.roadNumber = clean(roadNumber);
        this.postalCode = clean(postalCode);
        this.directions = clean(directions);
        this.formattedAddress = formattedAddress.trim();
    }

    public void markDefault(boolean value) { this.defaultAddress = value; }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public AddressLabel getLabel() { return label; }
    public UUID getDivisionId() { return divisionId; }
    public UUID getDistrictId() { return districtId; }
    public UUID getUpazilaId() { return upazilaId; }
    public UUID getAreaId() { return areaId; }
    public UUID getLocationId() { return locationId; }
    public String getHouseNumber() { return houseNumber; }
    public String getRoadNumber() { return roadNumber; }
    public String getPostalCode() { return postalCode; }
    public String getDirections() { return directions; }
    public String getFormattedAddress() { return formattedAddress; }
    public boolean isDefaultAddress() { return defaultAddress; }
    public Instant getCreatedAt() { return createdAt; }
}
