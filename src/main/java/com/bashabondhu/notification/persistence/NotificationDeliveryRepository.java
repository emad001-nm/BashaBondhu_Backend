package com.bashabondhu.notification.persistence;

import com.bashabondhu.notification.domain.NotificationDelivery;
import com.bashabondhu.notification.domain.NotificationDeliveryStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.UUID;

public interface NotificationDeliveryRepository extends MongoRepository<NotificationDelivery, UUID> {
    long countByStatus(NotificationDeliveryStatus status);
}
