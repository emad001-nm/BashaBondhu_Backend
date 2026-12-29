package com.bashabondhu.catalog.application;

import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.annotation.Transactional;

/** Seeds the initial editable catalogue once without overwriting later Admin changes. */
@Component
@Order(15)
@ConditionalOnProperty(prefix = "app.catalog-seed", name = "enabled", havingValue = "true")
public class DefaultServiceCategorySeeder implements ApplicationRunner {
    private final ServiceCategoryRepository categories;
    public DefaultServiceCategorySeeder(ServiceCategoryRepository categories) { this.categories = categories; }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        // Seed only a fresh catalogue. After the first insert, Admin owns every record,
        // including renamed, deactivated, or removed entries.
        if (categories.count() > 0) return;
        for (Definition definition : catalogue()) {
            String parentSlug = slug(definition.name());
            ServiceCategory parent = categories.findBySlugIgnoreCase(parentSlug).orElseGet(() -> categories.save(
                    new ServiceCategory(null, definition.name(), parentSlug, definition.description(), null,
                            definition.icon(), definition.order(), true)));
            if (parent.getParentId() != null || !parent.isActive()) continue;
            int childOrder = 1;
            for (String childName : definition.children()) {
                String childSlug = slug(childName);
                if (categories.findBySlugIgnoreCase(childSlug).isEmpty()) {
                    categories.save(new ServiceCategory(parent.getId(), childName, childSlug, null, null,
                            definition.icon(), childOrder, true));
                }
                childOrder++;
            }
        }
    }

    private List<Definition> catalogue() {
        return List.of(
            new Definition("Electrical Services", "Wiring, fixtures and electrical fault repair.", "Zap", 1, List.of("Electrical wiring", "Fan installation", "Light installation", "Switch replacement", "Socket repair", "Circuit breaker repair", "Electrical troubleshooting")),
            new Definition("Plumbing Services", "Water supply, bathroom fixtures and pipe repair.", "Droplets", 2, List.of("Water leakage repair", "Tap installation", "Basin installation", "Bathroom plumbing", "Toilet repair", "Water tank cleaning", "Pipe installation")),
            new Definition("AC and Cooling Services", "Air conditioning installation, servicing and diagnosis.", "Wrench", 3, List.of("AC servicing", "AC installation", "AC repair", "AC inspection", "Cooling problem diagnosis", "AC relocation")),
            new Definition("Appliance Repair", "Repair and inspection for household appliances.", "Package", 4, List.of("Refrigerator repair", "Washing machine repair", "Television repair", "Microwave repair", "Water purifier repair", "Small appliance repair")),
            new Definition("Cleaning Services", "Home, office and furniture cleaning.", "Sparkles", 5, List.of("Full home cleaning", "Bathroom cleaning", "Kitchen cleaning", "Sofa cleaning", "Carpet cleaning", "Office cleaning")),
            new Definition("Pest Control", "Targeted pest treatment for homes and workplaces.", "Shield", 6, List.of("Cockroach control", "Termite control", "Mosquito control", "Bedbug control", "Rodent control")),
            new Definition("Carpentry", "Door, furniture and fixture repair or installation.", "Wrench", 7, List.of("Door repair", "Furniture repair", "Cabinet installation", "Lock installation", "Furniture assembly")),
            new Definition("Painting and Renovation", "Painting and small interior repair work.", "Paintbrush", 8, List.of("Wall painting", "Interior painting", "Tile repair", "Wall repair", "Minor renovation", "Ceiling repair")),
            new Definition("Shifting Services", "Packing, moving and loading support for homes and offices.", "Truck", 9, List.of("Home shifting", "Office shifting", "Furniture moving", "Packing services", "Loading and unloading")),
            new Definition("General Maintenance", "Small household installation and maintenance work.", "House", 10, List.of("Handyman services", "Wall drilling", "Curtain installation", "Shelf installation", "Minor home repairs"))
        );
    }

    private String slug(String value) { return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", ""); }
    private record Definition(String name, String description, String icon, int order, List<String> children) {}
}
