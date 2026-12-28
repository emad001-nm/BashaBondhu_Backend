package com.bashabondhu.settings.persistence;

import com.bashabondhu.settings.domain.PlatformSettings;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PlatformSettingsRepository extends MongoRepository<PlatformSettings, String> {
}
