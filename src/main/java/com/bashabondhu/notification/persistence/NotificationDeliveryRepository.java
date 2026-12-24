package com.bashabondhu.notification.persistence;
import com.bashabondhu.notification.domain.*;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery,UUID>,JpaSpecificationExecutor<NotificationDelivery>{long countByStatus(NotificationDeliveryStatus status);}
