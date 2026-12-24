package com.bashabondhu.support.persistence;
import com.bashabondhu.support.domain.SupportCategory;import org.springframework.data.jpa.repository.JpaRepository;import java.util.*;
public interface SupportCategoryRepository extends JpaRepository<SupportCategory,UUID>{List<SupportCategory> findAllByOrderByDisplayOrderAscNameAsc();boolean existsBySlugIgnoreCase(String slug);}
