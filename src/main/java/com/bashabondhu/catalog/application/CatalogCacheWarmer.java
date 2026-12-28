package com.bashabondhu.catalog.application;

import com.bashabondhu.catalog.api.CatalogSort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/** Populates the most common first page before the instance reports ready. */
@Component
public class CatalogCacheWarmer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CatalogCacheWarmer.class);
    private final CatalogListingService listing;

    public CatalogCacheWarmer(CatalogListingService listing) {
        this.listing = listing;
    }

    @Override
    public void run(ApplicationArguments args) {
        long started = System.nanoTime();
        try {
            // Matches ServiceListingPage's unfiltered first request exactly.
            listing.search(null, null, null, null, false, null, null, null,
                    CatalogSort.POPULARITY, PageRequest.of(0, 12));
            log.info("Warmed the default service listing in {} ms",
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
        } catch (RuntimeException exception) {
            // Keep startup available if MySQL or Redis is temporarily unavailable.
            log.warn("Could not warm the default service listing: {}", exception.getMessage());
        }
    }
}
