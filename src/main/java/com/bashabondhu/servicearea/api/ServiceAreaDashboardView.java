package com.bashabondhu.servicearea.api;

import java.util.List;

public record ServiceAreaDashboardView(int activeLocations, int coveredLocations, int unservedLeafLocations,
        int availableProviders, List<ServiceAreaView> locations, int totalLocations, int totalPages, int page, int size) {}
