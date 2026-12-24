package com.bashabondhu.admin.api;

import com.bashabondhu.admin.domain.ManagerPermission;
import java.util.List;

public record ManagerOptionsView(List<String> categorySlugs, List<RegionOption> regions,
                                List<ManagerPermission> permissions) {
    public record RegionOption(String code, String name) {}
}
