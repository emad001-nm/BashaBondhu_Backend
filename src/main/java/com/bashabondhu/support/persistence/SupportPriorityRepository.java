package com.bashabondhu.support.persistence;
import com.bashabondhu.support.domain.SupportPriority;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface SupportPriorityRepository extends JpaRepository<SupportPriority,UUID>{List<SupportPriority> findAllByOrderBySortOrderAscNameAsc();boolean existsByCodeIgnoreCase(String code);}
