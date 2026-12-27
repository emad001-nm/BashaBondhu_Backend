package com.bashabondhu.catalog.api;

import com.bashabondhu.catalog.application.ServiceCategoryManagementService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.cache.annotation.Cacheable;
import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class ServiceCategoryController {
    private final ServiceCategoryManagementService categories;
    public ServiceCategoryController(ServiceCategoryManagementService categories) { this.categories = categories; }
    @GetMapping
    @Cacheable(cacheNames = "public-categories", key = "#activeOnly")
    public List<ServiceCategoryView> list(@RequestParam(defaultValue = "true") boolean activeOnly) {
        return categories.list(activeOnly);
    }
}
