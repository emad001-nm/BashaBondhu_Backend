package com.bashabondhu.workspace.regional_operator;

import java.util.List;

public record RegionalOperatorOverviewView(
        List<String> assignedDivisions,
        List<String> assignedDistricts,
        long activeServiceAreas,
        long availableProviders,
        long pendingBookings,
        long completedBookings,
        long openComplaints,
        double serviceCoveragePercent,
        long assignedLocationCount) {}
