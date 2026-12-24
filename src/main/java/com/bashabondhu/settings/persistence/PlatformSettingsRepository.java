package com.bashabondhu.settings.persistence;
import com.bashabondhu.settings.domain.PlatformSettings;import org.springframework.data.jpa.repository.JpaRepository;
public interface PlatformSettingsRepository extends JpaRepository<PlatformSettings,String>{}
