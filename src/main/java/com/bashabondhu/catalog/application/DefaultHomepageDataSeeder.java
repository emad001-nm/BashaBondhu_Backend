package com.bashabondhu.catalog.application;

import com.bashabondhu.catalog.domain.PricingMethod;
import com.bashabondhu.catalog.domain.ServiceCategory;
import com.bashabondhu.catalog.domain.ServiceOffering;
import com.bashabondhu.catalog.persistence.ServiceCategoryRepository;
import com.bashabondhu.catalog.persistence.ServiceOfferingRepository;
import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import com.bashabondhu.servicearea.domain.ServiceAreaCoverage;
import com.bashabondhu.servicearea.domain.ServiceCoverageStatus;
import com.bashabondhu.servicearea.persistence.ServiceAreaCoverageRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds default local editorial category images (only where unset),
 * initial starter services (only when services table is empty), and
 * initial division coverage rules (only when coverages table is empty).
 * Never overwrites Admin edits on subsequent startups.
 */
@Component
@Order(20)
public class DefaultHomepageDataSeeder implements ApplicationRunner {
    private static final Map<String, String> DEFAULT_CATEGORY_IMAGES = Map.ofEntries(
            Map.entry("electrical-services", "/images/categories/electrical.jpg"),
            Map.entry("plumbing-services", "/images/categories/plumbing.jpg"),
            Map.entry("ac-and-cooling-services", "/images/hero-technician.jpg"),
            Map.entry("appliance-repair", "/images/categories/appliance.jpg"),
            Map.entry("carpentry", "/images/categories/carpentry.jpg"),
            Map.entry("shifting-services", "/images/categories/shifting.jpg"),
            Map.entry("general-maintenance", "/images/categories/maintenance.jpg")
    );

    private final ServiceCategoryRepository categories;
    private final ServiceOfferingRepository services;
    private final LocationRepository locations;
    private final ServiceAreaCoverageRepository coverages;

    public DefaultHomepageDataSeeder(ServiceCategoryRepository categories,
                                     ServiceOfferingRepository services,
                                     LocationRepository locations,
                                     ServiceAreaCoverageRepository coverages) {
        this.categories = categories;
        this.services = services;
        this.locations = locations;
        this.coverages = coverages;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        backfillMissingCategoryImages();
        seedInitialServices();
        seedInitialCoverage();
    }

    private void backfillMissingCategoryImages() {
        for (Map.Entry<String, String> entry : DEFAULT_CATEGORY_IMAGES.entrySet()) {
            categories.findBySlugIgnoreCase(entry.getKey()).ifPresent(category -> {
                if (category.getImageUrl() == null || category.getImageUrl().isBlank()) {
                    category.updateDetails(
                            category.getName(),
                            category.getSlug(),
                            category.getDescription(),
                            entry.getValue(),
                            category.getIconKey(),
                            category.getDisplayOrder()
                    );
                    categories.save(category);
                }
            });
        }
    }

    private void seedInitialServices() {
        if (services.count() > 0) return;
        List<ServiceSeed> defaults = List.of(
                new ServiceSeed(
                        "ac-servicing",
                        "AC Jet Wash & Servicing",
                        "ac-jet-wash-servicing",
                        "Thorough indoor and outdoor unit cleaning, filter wash, drain check, and cooling performance test.",
                        PricingMethod.FIXED_PRICE,
                        new BigDecimal("650"),
                        60,
                        List.of("Indoor evaporator & filter wash", "Outdoor condenser cleaning", "Drain pipe flush & airflow check"),
                        List.of("Gas refilling", "Replacement PCB or capacitor parts"),
                        List.of("Clear access beneath the indoor unit", "Running water connection nearby"),
                        false
                ),
                new ServiceSeed(
                        "electrical-wiring",
                        "Electrical Fault Check & Repair",
                        "electrical-fault-check-repair",
                        "Safe diagnosis and repair for tripped breakers, dead sockets, loose wiring, and switchboard faults.",
                        PricingMethod.STARTING_FROM,
                        new BigDecimal("350"),
                        45,
                        List.of("Circuit inspection & continuity test", "Switch or socket tightening/replacement", "Basic load safety check"),
                        List.of("Heavy concealed rewiring materials", "Main meter upgrades"),
                        List.of("Access to the DB box / breaker panel"),
                        false
                ),
                new ServiceSeed(
                        "water-leakage-repair",
                        "Plumbing Leak & Faucet Repair",
                        "plumbing-leak-faucet-repair",
                        "Quick fix for dripping taps, leaking sink traps, loose angle valves, and minor pipe seepage.",
                        PricingMethod.STARTING_FROM,
                        new BigDecimal("300"),
                        45,
                        List.of("Leak source inspection", "Tap washer/cartridge or valve repair", "Post-repair water pressure test"),
                        List.of("Tile breaking or concealed wall replacement", "New sanitary fixtures"),
                        List.of("Main water shut-off valve accessible"),
                        false
                ),
                new ServiceSeed(
                        "full-home-cleaning",
                        "Full Home Deep Cleaning",
                        "full-home-deep-cleaning",
                        "Detailed floor, bathroom, kitchen, window, and surface cleaning by an equipped team.",
                        PricingMethod.STARTING_FROM,
                        new BigDecimal("2500"),
                        180,
                        List.of("Kitchen degreasing & bathroom scrubbing", "Floor mopping & glass wiping", "Dusting fans, lights & skirting"),
                        List.of("Exterior high-rise glass cleaning", "Paint stain scraping"),
                        List.of("Electricity and running water available"),
                        false
                ),
                new ServiceSeed(
                        "refrigerator-repair",
                        "Refrigerator Inspection & Repair",
                        "refrigerator-inspection-repair",
                        "Diagnosis for cooling loss, unusual noise, ice buildup, thermostat, or compressor issues.",
                        PricingMethod.INSPECTION_REQUIRED,
                        null,
                        60,
                        List.of("Full cooling & thermostat inspection", "Written repair quote before work", "Door gasket check"),
                        List.of("Spare compressor or gas cost unless approved"),
                        List.of("Keep fridge plugged in before technician arrives"),
                        false
                ),
                new ServiceSeed(
                        "door-repair",
                        "Door, Lock & Hinge Repair",
                        "door-lock-hinge-repair",
                        "Fix misaligned wooden doors, jammed locks, loose hinges, and cabinet fittings cleanly.",
                        PricingMethod.STARTING_FROM,
                        new BigDecimal("400"),
                        60,
                        List.of("Hinge alignment & tightening", "Lock cylinder check or swap", "Handle adjustment"),
                        List.of("New lock or wooden door frame price"),
                        List.of("Replacement hardware ready if upgrading"),
                        false
                ),
                new ServiceSeed(
                        "interior-painting",
                        "Interior Wall Painting",
                        "interior-wall-painting",
                        "Clean putty touch-ups, priming, and smooth coat interior painting with floor protection.",
                        PricingMethod.QUOTATION_REQUIRED,
                        null,
                        240,
                        List.of("On-site wall measurement", "Color & finish quotation", "Drop-cloth floor protection"),
                        List.of("Major damp waterproofing unless quoted"),
                        List.of("Preferred wall shade idea if available"),
                        false
                ),
                new ServiceSeed(
                        "home-shifting",
                        "Home Shifting & Packing",
                        "home-shifting-packing",
                        "Planned packing, careful loading, transport, and unloading for apartments and offices.",
                        PricingMethod.QUOTATION_REQUIRED,
                        null,
                        240,
                        List.of("Item survey & written quotation", "Trained loading/unloading crew", "Safe furniture handling"),
                        List.of("Building lift or parking fees"),
                        List.of("Pickup & destination floor details"),
                        false
                ),
                new ServiceSeed(
                        "wall-drilling",
                        "Wall Drilling & Shelf Mounting",
                        "wall-drilling-shelf-mounting",
                        "Accurate drilling and mounting for curtains, mirrors, shelves, TV brackets, and wall frames.",
                        PricingMethod.FIXED_PRICE,
                        new BigDecimal("350"),
                        45,
                        List.of("Laser/spirit-level alignment", "Drilling & rawl plug anchoring", "Clean dust wipe-down"),
                        List.of("TV bracket or shelf hardware itself"),
                        List.of("Confirm no concealed pipes behind target wall"),
                        false
                )
        );

        for (ServiceSeed seed : defaults) {
            if (services.existsBySlugIgnoreCase(seed.slug())) continue;
            String categorySlug = categories.findBySlugIgnoreCase(seed.categorySlug())
                    .filter(ServiceCategory::isActive)
                    .map(ServiceCategory::getSlug)
                    .orElseGet(() -> categories.findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc().stream()
                            .findFirst().map(ServiceCategory::getSlug).orElse(seed.categorySlug()));
            services.save(new ServiceOffering(
                    categorySlug,
                    seed.name(),
                    seed.slug(),
                    seed.description(),
                    seed.pricingMethod(),
                    seed.startingPrice(),
                    seed.estimatedMinutes(),
                    seed.included(),
                    seed.excluded(),
                    seed.requirements(),
                    seed.warrantyEligible(),
                    true
            ));
        }
    }

    private void seedInitialCoverage() {
        if (coverages.count() > 0) return;
        List<LocationNode> divisions = locations.findByLevelAndActiveTrueOrderByNameAsc(LocationLevel.DIVISION);
        for (LocationNode div : divisions) {
            String name = div.getName().toLowerCase();
            ServiceCoverageStatus status = name.contains("dhaka")
                    ? ServiceCoverageStatus.ACTIVE
                    : (name.contains("chattogram") || name.contains("chittagong") || name.contains("sylhet"))
                        ? ServiceCoverageStatus.COMING_SOON
                        : ServiceCoverageStatus.NOT_AVAILABLE;
            if (status != ServiceCoverageStatus.NOT_AVAILABLE) {
                coverages.save(new ServiceAreaCoverage(div.getId(), status == ServiceCoverageStatus.ACTIVE, null, null));
                if (status == ServiceCoverageStatus.COMING_SOON) {
                    var rule = coverages.findByLocationId(div.getId()).orElseThrow();
                    rule.update(ServiceCoverageStatus.COMING_SOON, null, null);
                    coverages.save(rule);
                }
            }
        }
    }

    private record ServiceSeed(
            String categorySlug,
            String name,
            String slug,
            String description,
            PricingMethod pricingMethod,
            BigDecimal startingPrice,
            int estimatedMinutes,
            List<String> included,
            List<String> excluded,
            List<String> requirements,
            boolean warrantyEligible
    ) {}
}
