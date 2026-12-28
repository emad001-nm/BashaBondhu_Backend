package com.bashabondhu.notification.persistence;

import com.bashabondhu.notification.domain.NotificationChannel;
import com.bashabondhu.notification.domain.NotificationEvent;
import com.bashabondhu.notification.domain.NotificationRule;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRuleRepository extends MongoRepository<NotificationRule, UUID> {
    Optional<NotificationRule> findByEventTypeAndChannel(NotificationEvent event, NotificationChannel channel);
}
