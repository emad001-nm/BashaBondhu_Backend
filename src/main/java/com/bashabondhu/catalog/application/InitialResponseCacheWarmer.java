package com.bashabondhu.catalog.application;

import com.bashabondhu.admin.application.AdminService;
import com.bashabondhu.catalog.api.CatalogSort;
import com.bashabondhu.catalog.api.ServiceCategoryController;
import com.bashabondhu.location.api.LocationBrowseController;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.provider.api.PublicProviderController;
import com.bashabondhu.publicapi.PublicHomepageController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

/** Warms the hottest public and dashboard caches asynchronously after startup. */
@Component
public class InitialResponseCacheWarmer {
    private static final Logger log = LoggerFactory.getLogger(InitialResponseCacheWarmer.class);
    private final CatalogListingService catalog;
    private final ServiceDetailsService serviceDetails;
    private final ServiceManagementService serviceManagement;
    private final ServiceCategoryManagementService serviceCategories;
    private final AdminService admin;
    private final ServiceCategoryController publicCategories;
    private final LocationBrowseController publicLocations;
    private final PublicHomepageController publicHomepage;
    private final PublicProviderController publicProviders;
    private final Executor executor;

    public InitialResponseCacheWarmer(CatalogListingService catalog,
                                      ServiceDetailsService serviceDetails,
                                      ServiceManagementService serviceManagement,
                                      ServiceCategoryManagementService serviceCategories,
                                      AdminService admin,
                                      ServiceCategoryController publicCategories,
                                      LocationBrowseController publicLocations,
                                      PublicHomepageController publicHomepage,
                                      PublicProviderController publicProviders,
                                      @Qualifier("applicationTaskExecutor") Executor executor) {
        this.catalog = catalog;
        this.serviceDetails = serviceDetails;
        this.serviceManagement = serviceManagement;
        this.serviceCategories = serviceCategories;
        this.admin = admin;
        this.publicCategories = publicCategories;
        this.publicLocations = publicLocations;
        this.publicHomepage = publicHomepage;
        this.publicProviders = publicProviders;
        this.executor = executor;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        executor.execute(() -> {
            warm("public categories", () -> publicCategories.list(true));
            warm("public divisions", () -> publicLocations.browse(null, LocationLevel.DIVISION, null));
            warm("public homepage meta", publicHomepage::homepageMeta);
            warm("public service listing (homepage)", () -> {
                var popular = catalog.search(null, null, null, null, false,
                        null, null, null, CatalogSort.POPULARITY, PageRequest.of(0, 8));
                popular.getContent().forEach(item ->
                        warm("service details (" + item.name() + ")", () -> serviceDetails.getDetails(item.id(), null)));
            });
            warm("public service listing (all)", () -> catalog.search(null, null, null, null, false,
                    null, null, null, CatalogSort.POPULARITY, PageRequest.of(0, 12)));
            warm("featured providers", () -> publicProviders.featured(null, 6));
            warm("public provider search", () -> publicProviders.search(null, null, null, null, null, null, false, true, 0, 12));
            warmDefaultDivision();
            warm("admin service categories", () -> serviceCategories.list(false));
            warm("admin service list", () -> serviceManagement.list(null, null, null,
                    PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "name"))));
            warm("admin overview", admin::overview);
        });
    }

    private void warmDefaultDivision() {
        try {
            var divisions = publicLocations.browse(null, LocationLevel.DIVISION, null);
            var dhaka = divisions.stream()
                    .filter(d -> d.name() != null && d.name().toLowerCase().contains("dhaka"))
                    .findFirst()
                    .orElse(null);
            if (dhaka == null) return;
            var dhakaId = dhaka.id();
            warm("public service listing (Dhaka, catalog)", () -> {
                var popularDhaka = catalog.search(null, null, null, dhakaId, false,
                        null, null, null, CatalogSort.POPULARITY, PageRequest.of(0, 12));
                popularDhaka.getContent().stream().limit(8).forEach(item ->
                        warm("service details Dhaka (" + item.name() + ")", () -> serviceDetails.getDetails(item.id(), dhakaId)));
            });
            warm("featured providers (Dhaka)", () -> publicProviders.featured(dhakaId, 6));
            warm("public provider search (Dhaka)", () -> publicProviders.search(null, null, dhakaId, null, null, null, false, true, 0, 12));
        } catch (RuntimeException exception) {
            log.warn("Could not warm default division caches: {}", exception.getMessage());
        }
    }

    private void warm(String name, Runnable action) {
        long started = System.nanoTime();
        try {
            action.run();
            log.info("Warmed {} in {} ms", name, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        } catch (RuntimeException exception) {
            // A cache or database outage must not keep the API from serving traffic.
            log.warn("Could not warm {}: {}", name, exception.getMessage());
        }
    }
}
