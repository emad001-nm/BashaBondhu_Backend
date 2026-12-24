package com.bashabondhu.notification.persistence;
import com.bashabondhu.notification.domain.*;import java.util.*;import org.springframework.data.jpa.repository.JpaRepository;
public interface NotificationRuleRepository extends JpaRepository<NotificationRule,UUID>{Optional<NotificationRule> findByEventTypeAndChannel(NotificationEvent event,NotificationChannel channel);}
