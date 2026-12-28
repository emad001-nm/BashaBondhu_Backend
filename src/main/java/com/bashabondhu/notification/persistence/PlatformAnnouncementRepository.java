package com.bashabondhu.notification.persistence;

import com.bashabondhu.notification.domain.AnnouncementStatus;
import com.bashabondhu.notification.domain.PlatformAnnouncement;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.UUID;

public interface PlatformAnnouncementRepository extends MongoRepository<PlatformAnnouncement, UUID> {
    List<PlatformAnnouncement> findTop10ByStatusOrderByCreatedAtDesc(AnnouncementStatus status);
}
