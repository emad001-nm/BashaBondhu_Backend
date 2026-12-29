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
import java.util.Set;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds missing demonstration service slugs and initial division coverage rules.
 * Existing service records and Admin edits are retained on subsequent startups.
 */
@Component
@Order(20)
@ConditionalOnProperty(prefix = "app.catalog-seed", name = "enabled", havingValue = "true")
public class DefaultHomepageDataSeeder implements ApplicationRunner {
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
        seedInitialServices();
        seedInitialCoverage();
    }

    private void seedInitialServices() {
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
                        "fan-installation",
                        "Ceiling Fan Installation",
                        "ceiling-fan-installation",
                        "Secure ceiling fan installation with wiring, balancing, and a safe operating check.",
                        PricingMethod.STARTING_FROM,
                        new BigDecimal("450"),
                        60,
                        List.of("Mounting and wiring check", "Fan balance adjustment", "Speed and safety test"),
                        List.of("Fan unit and extended wiring materials"),
                        List.of("Confirm the ceiling hook or bracket is accessible"),
                        false
                ),
                new ServiceSeed(
                        "light-installation",
                        "Light Fixture Installation",
                        "light-fixture-installation",
                        "Install or replace indoor light fixtures with proper wiring and a final safety check.",
                        PricingMethod.STARTING_FROM,
                        new BigDecimal("350"),
                        45,
                        List.of("Fixture mounting", "Connection and insulation check", "Switch and light test"),
                        List.of("Light fixture and ceiling repair"),
                        List.of("Keep the existing switch and wiring accessible"),
                        false
                ),
                new ServiceSeed(
                        "switch-replacement",
                        "Switch Replacement",
                        "switch-replacement",
                        "Replace faulty wall switches and check the connection for safe, reliable operation.",
                        PricingMethod.FIXED_PRICE,
                        new BigDecimal("250"),
                        30,
                        List.of("Isolate the circuit", "Replace one standard switch", "Test the connection"),
                        List.of("Switch hardware and concealed wiring repair"),
                        List.of("Keep the distribution board accessible"),
                        false
                ),
                new ServiceSeed(
                        "socket-repair",
                        "Power Socket Repair",
                        "power-socket-repair",
                        "Diagnose and repair a loose or non-working household socket with a safety test.",
                        PricingMethod.STARTING_FROM,
                        new BigDecimal("300"),
                        35,
                        List.of("Socket and wiring inspection", "Minor connection repair", "Polarity and power test"),
                        List.of("New socket hardware and concealed rewiring"),
                        List.of("Keep the affected socket clear for inspection"),
                        false
                ),
                new ServiceSeed(
                        "circuit-breaker-repair",
                        "Circuit Breaker Inspection & Repair",
                        "circuit-breaker-inspection-repair",
                        "Inspect tripping breakers and complete an approved repair with a load safety check.",
                        PricingMethod.INSPECTION_REQUIRED,
                        null,
                        60,
                        List.of("Breaker and load inspection", "Fault diagnosis", "Written estimate before replacement"),
                        List.of("Replacement breaker and major panel work"),
                        List.of("Provide clear access to the distribution board"),
                        false
                ),
                new ServiceSeed(
                        "electrical-troubleshooting",
                        "Electrical Fault Diagnosis",
                        "electrical-fault-diagnosis",
                        "Trace common household electrical faults and explain the repair before work begins.",
                        PricingMethod.INSPECTION_REQUIRED,
                        null,
                        45,
                        List.of("Circuit and switchboard checks", "Fault source diagnosis", "Repair recommendation"),
                        List.of("Parts and major concealed wiring work"),
                        List.of("Describe the affected rooms or circuits when booking"),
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
            ServiceCategory category = categories.findBySlugIgnoreCase(seed.categorySlug())
                    .filter(ServiceCategory::isActive).orElse(null);
            if (category == null) continue;
            services.save(new ServiceOffering(
                    category.getSlug(),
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
        seedMissingSubcategoryServices();
    }

    /** Add a usable demo catalog result for active subcategories not represented by any service yet. */
    private void seedMissingSubcategoryServices() {
        Set<String> representedCategories = services.findAll().stream()
                .map(service -> service.getCategorySlug().toLowerCase(java.util.Locale.ROOT))
                .collect(java.util.stream.Collectors.toSet());
        List<ServiceCategory> activeCategories = categories.findByActiveTrueOrderByParentIdAscDisplayOrderAscNameAsc();
        Set<java.util.UUID> activeParents = activeCategories.stream().filter(category -> category.getParentId() == null)
                .map(ServiceCategory::getId).collect(java.util.stream.Collectors.toSet());
        for (ServiceCategory category : activeCategories) {
            if (category.getParentId() == null || !activeParents.contains(category.getParentId())) continue;
            String categorySlug = category.getSlug().toLowerCase(java.util.Locale.ROOT);
            if (representedCategories.contains(categorySlug)) continue;
            String serviceSlug = "demo-" + categorySlug + "-service";
            if (services.existsBySlugIgnoreCase(serviceSlug)) continue;
            String label = category.getName().trim();
            services.save(new ServiceOffering(
                    category.getSlug(),
                    label,
                    serviceSlug,
                    "Professional " + label.toLowerCase(java.util.Locale.ROOT)
                            + " for your home. Share the details and confirm the scope with your provider before work begins.",
                    PricingMethod.QUOTATION_REQUIRED,
                    null,
                    60,
                    List.of("Provider reviews the requested work", "Scope is agreed before service starts", "Completion check"),
                    List.of("Replacement parts and work outside the agreed scope"),
                    List.of("Provide access to the work area", "Describe any specific requirements when requesting service"),
                    false,
                    true
            ));
            representedCategories.add(categorySlug);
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
