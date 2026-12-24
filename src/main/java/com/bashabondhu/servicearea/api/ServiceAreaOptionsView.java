package com.bashabondhu.servicearea.api;

import java.util.List;
import java.util.UUID;

public record ServiceAreaOptionsView(List<StaffOption> managers, List<StaffOption> regionalOperators) {
    public record StaffOption(UUID id, String name, String email) {}
}
