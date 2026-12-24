package com.bashabondhu.notification.persistence;
import com.bashabondhu.notification.domain.PlatformAnnouncement;import java.util.UUID;import org.springframework.data.jpa.repository.JpaRepository;import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface PlatformAnnouncementRepository extends JpaRepository<PlatformAnnouncement,UUID>,JpaSpecificationExecutor<PlatformAnnouncement>{}
