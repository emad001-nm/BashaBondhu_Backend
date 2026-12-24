package com.bashabondhu.admin.persistence;

import com.bashabondhu.admin.domain.ManagerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ManagerProfileRepository extends JpaRepository<ManagerProfile, UUID> {}
