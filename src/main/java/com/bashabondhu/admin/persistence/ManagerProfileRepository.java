package com.bashabondhu.admin.persistence;

import com.bashabondhu.admin.domain.ManagerProfile;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.UUID;

public interface ManagerProfileRepository extends MongoRepository<ManagerProfile, UUID> {
}
