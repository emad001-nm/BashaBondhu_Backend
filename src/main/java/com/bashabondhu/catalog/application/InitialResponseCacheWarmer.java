package com.bashabondhu.catalog.application;

import com.bashabondhu.admin.application.AdminService;
import com.bashabondhu.catalog.api.CatalogSort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/** Warms the first responses shown after a backend instance becomes ready. */
@Component
public class InitialResponseCacheWarmer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(InitialResponseCacheWarmer.class);
    private final CatalogListingService catalog;
    private final ServiceManagementService serviceManagement;
    private final ServiceCategoryManagementService serviceCategories;
    private final AdminService admin;

    public InitialResponseCacheWarmer(CatalogListingService catalog,
                                      ServiceManagementService serviceManagement,
                                      ServiceCategoryManagementService serviceCategories,
                                      AdminService admin) {
        this.catalog = catalog;
        this.serviceManagement = serviceManagement;
        this.serviceCategories = serviceCategories;
        this.admin = admin;
    }

    @Override
    public void run(ApplicationArguments args) {
        warm("public service listing", () -> catalog.search(null, null, null, null, false,
                null, null, null, CatalogSort.POPULARITY, PageRequest.of(0, 12)));
        warm("admin service list", () -> serviceManagement.list(null, null, null,
                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "name"))));
        warm("admin service categories", () -> serviceCategories.list(false));
        warm("admin overview", admin::overview);
    }

    private void warm(String name, Runnable action) {
        long started = System.nanoTime();
        try {
            action.run();
            log.info("Warmed {} in {} ms", name, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        } catch (RuntimeException exception) {
            // A cache or database outage must not keep the API from starting.
            log.warn("Could not warm {}: {}", name, exception.getMessage());
        }
    }
}
