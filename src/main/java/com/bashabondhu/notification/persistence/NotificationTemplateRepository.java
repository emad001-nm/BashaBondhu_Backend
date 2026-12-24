package com.bashabondhu.notification.persistence;
import com.bashabondhu.notification.domain.*;import java.util.*;import org.springframework.data.jpa.repository.JpaRepository;
public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate,UUID>{Optional<NotificationTemplate> findByEventTypeAndChannel(NotificationEvent event,NotificationChannel channel);}
