package com.bashabondhu.catalog.api;

import java.util.UUID;

public record PricingServiceView(UUID id, String name, String categorySlug, boolean active,
        PricingVersionView currentVersion, PricingVersionView nextVersion, long versionCount) {}
