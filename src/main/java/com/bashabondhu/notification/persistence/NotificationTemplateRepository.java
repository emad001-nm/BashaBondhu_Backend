package com.bashabondhu.notification.persistence;

import com.bashabondhu.notification.domain.NotificationChannel;
import com.bashabondhu.notification.domain.NotificationEvent;
import com.bashabondhu.notification.domain.NotificationTemplate;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;
import java.util.UUID;

public interface NotificationTemplateRepository extends MongoRepository<NotificationTemplate, UUID> {
    Optional<NotificationTemplate> findByEventTypeAndChannel(NotificationEvent event, NotificationChannel channel);
}
