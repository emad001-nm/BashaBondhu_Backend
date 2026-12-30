package com.bashabondhu.booking.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.Instant;
import java.util.UUID;

@Document(collection = "customer_addresses")
@CompoundIndex(name = "ix_customer_addresses_customer", def = "{'customer_id': 1, 'created_at': -1}")
public class CustomerAddress {
    @Id
    private UUID id;
    @Field("customer_id")
    private UUID customerId;
    private AddressLabel label;
    @Field("division_id")
    private UUID divisionId;
    @Field("district_id")
    private UUID districtId;
    @Field("upazila_id")
    private UUID upazilaId;
    @Field("union_id")
    private UUID unionId;
    @Field("area_id")
    private UUID areaId;
    @Field("location_id")
    private UUID locationId;
    @Field("house_number")
    private String houseNumber;
    @Field("road_number")
    private String roadNumber;
    @Field("postal_code")
    private String postalCode;
    private String directions;
    @Field("formatted_address")
    private String formattedAddress;
    @Field("is_default")
    private boolean defaultAddress;
    @Field("created_at")
    private Instant createdAt;

    protected CustomerAddress() {}

    public CustomerAddress(UUID customerId, AddressLabel label, UUID divisionId, UUID districtId,
                           UUID upazilaId, UUID unionId, UUID areaId, UUID locationId, String houseNumber,
                           String roadNumber, String postalCode, String directions, String formattedAddress) {
        this.id = UUID.randomUUID();
        this.customerId = customerId;
        this.label = label == null ? AddressLabel.HOME : label;
        this.divisionId = divisionId;
        this.districtId = districtId;
        this.upazilaId = upazilaId;
        this.unionId = unionId;
        this.areaId = areaId;
        this.locationId = locationId;
        this.houseNumber = clean(houseNumber);
        this.roadNumber = clean(roadNumber);
        this.postalCode = clean(postalCode);
        this.directions = clean(directions);
        this.formattedAddress = formattedAddress.trim();
        this.createdAt = Instant.now();
    }

    private static String clean(String v) { return v == null || v.isBlank() ? null : v.trim(); }

    public void update(AddressLabel label, UUID divisionId, UUID districtId, UUID upazilaId, UUID unionId, UUID areaId,
                       UUID locationId, String houseNumber, String roadNumber, String postalCode,
                       String directions, String formattedAddress) {
        this.label = label == null ? AddressLabel.HOME : label;
        this.divisionId = divisionId;
        this.districtId = districtId;
        this.upazilaId = upazilaId;
        this.unionId = unionId;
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
    public UUID getUnionId() { return unionId; }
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
