package com.bashabondhu.location.application;

import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/** Seeds reviewed location data in local development. The location names live in a data resource. */
@Component
@Profile("local")
@Order(10)
@ConditionalOnProperty(prefix = "app.location-seed", name = "enabled", havingValue = "true")
public class BangladeshLocationSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(BangladeshLocationSeeder.class);
    private static final String DATA_RESOURCE = "data/bangladesh-locations.tsv";

    private final LocationRepository locations;
    private final MongoTemplate mongoTemplate;

    public BangladeshLocationSeeder(LocationRepository locations, MongoTemplate mongoTemplate) {
        this.locations = locations;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<SeedRow> rows = readRows();
        Map<String, List<LocationNode>> childrenByParent = new HashMap<>();
        for (LocationNode location : locations.findAll()) {
            childrenByParent.computeIfAbsent(parentKey(location.getParentId()), ignored -> new ArrayList<>()).add(location);
        }

        Map<String, LocationNode> seededByCode = new HashMap<>();
        List<LocationNode> inserted = new ArrayList<>();
        List<LocationNode> updated = new ArrayList<>();
        Set<UUID> claimedExisting = new HashSet<>();

        for (SeedRow row : rows) {
            LocationNode parent = row.parentCode().isEmpty() ? null : seededByCode.get(row.parentCode());
            if (!row.parentCode().isEmpty() && parent == null) {
                throw new IllegalStateException("Location seed parent must appear before its child: " + row.parentCode());
            }

            String parentKey = parentKey(parent == null ? null : parent.getId());
            List<LocationNode> siblings = childrenByParent.computeIfAbsent(parentKey, ignored -> new ArrayList<>());
            LocationNode existing = findExisting(siblings, row, claimedExisting);
            if (existing == null) {
                existing = new LocationNode(parent == null ? null : parent.getId(), row.name(), row.code(), row.level(), null);
                siblings.add(existing);
                inserted.add(existing);
            } else if (!existing.getCode().equals(row.code()) || !existing.getName().equals(row.name())) {
                existing.update(row.name(), row.code(), existing.getRegionalOperatorId());
                updated.add(existing);
            }
            claimedExisting.add(existing.getId());
            seededByCode.put(row.code(), existing);
        }

        for (int start = 0; start < inserted.size(); start += 250) {
            mongoTemplate.insertAll(inserted.subList(start, Math.min(start + 250, inserted.size())));
        }
        if (!updated.isEmpty()) locations.saveAll(updated);
        if (!inserted.isEmpty() || !updated.isEmpty()) {
            log.info("Local Bangladesh location seed applied: {} inserted, {} refreshed, {} hierarchy records available",
                    inserted.size(), updated.size(), rows.size());
        }
    }

    private List<SeedRow> readRows() {
        ClassPathResource resource = new ClassPathResource(DATA_RESOURCE);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            List<SeedRow> rows = new ArrayList<>();
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (header) {
                    header = false;
                    continue;
                }
                if (line.isBlank()) continue;
                String[] cells = line.split("\\t", -1);
                if (cells.length != 4) throw new IllegalStateException("Malformed location seed row: " + line);
                rows.add(new SeedRow(LocationLevel.valueOf(cells[0]), cells[1], cells[2], cells[3]));
            }
            if (rows.isEmpty()) throw new IllegalStateException("Location seed resource is empty: " + DATA_RESOURCE);
            return rows;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read location seed resource: " + DATA_RESOURCE, exception);
        }
    }

    private LocationNode findExisting(List<LocationNode> siblings, SeedRow row, Set<UUID> claimed) {
        for (LocationNode sibling : siblings) {
            if (!claimed.contains(sibling.getId()) && sibling.getCode().equalsIgnoreCase(row.code())) return sibling;
        }
        String normalizedName = normalize(row.name());
        for (LocationNode sibling : siblings) {
            if (!claimed.contains(sibling.getId()) && normalize(sibling.getName()).equals(normalizedName)) return sibling;
        }

        LocationNode nearMatch = null;
        for (LocationNode sibling : siblings) {
            if (claimed.contains(sibling.getId())) continue;
            if (editDistance(normalize(sibling.getName()), normalizedName) <= 2) {
                if (nearMatch != null) return null;
                nearMatch = sibling;
            }
        }
        return nearMatch;
    }

    private String parentKey(UUID parentId) {
        return parentId == null ? "ROOT" : parentId.toString();
    }

    private String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private int editDistance(String left, String right) {
        int[] previous = new int[right.length() + 1];
        for (int j = 0; j <= right.length(); j++) previous[j] = j;
        for (int i = 1; i <= left.length(); i++) {
            int[] current = new int[right.length() + 1];
            current[0] = i;
            for (int j = 1; j <= right.length(); j++) {
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1),
                        previous[j - 1] + (left.charAt(i - 1) == right.charAt(j - 1) ? 0 : 1));
            }
            previous = current;
        }
        return previous[right.length()];
    }

    private record SeedRow(LocationLevel level, String code, String parentCode, String name) {}
}
