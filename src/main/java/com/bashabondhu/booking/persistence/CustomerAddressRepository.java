package com.bashabondhu.booking.persistence;

import com.bashabondhu.booking.domain.CustomerAddress;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerAddressRepository extends MongoRepository<CustomerAddress, UUID> {
    List<CustomerAddress> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    Optional<CustomerAddress> findByIdAndCustomerId(UUID id, UUID customerId);
}
