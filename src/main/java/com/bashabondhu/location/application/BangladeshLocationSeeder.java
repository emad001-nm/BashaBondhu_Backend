package com.bashabondhu.location.application;

import com.bashabondhu.location.domain.LocationLevel;
import com.bashabondhu.location.domain.LocationNode;
import com.bashabondhu.location.persistence.LocationRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Initial country, division and district records. Deeper administrative units stay editable/importable in Admin. */
@Component
@Order(10)
public class BangladeshLocationSeeder implements ApplicationRunner {
    private final LocationRepository locations;
    public BangladeshLocationSeeder(LocationRepository locations) { this.locations = locations; }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        LocationNode country = locations.findByParentIdIsNullAndCodeIgnoreCase("BD")
                .orElseGet(() -> locations.save(new LocationNode(null, "Bangladesh", "BD", LocationLevel.COUNTRY, null)));
        for (Division division : divisions()) {
            LocationNode divisionNode = locations.findByParentIdAndCodeIgnoreCase(country.getId(), division.code())
                    .orElseGet(() -> locations.save(new LocationNode(country.getId(), division.name(), division.code(), LocationLevel.DIVISION, null)));
            for (String district : division.districts()) {
                String code = slug(district);
                if (locations.findByParentIdAndCodeIgnoreCase(divisionNode.getId(), code).isEmpty())
                    locations.save(new LocationNode(divisionNode.getId(), district, code, LocationLevel.DISTRICT, null));
            }
        }
    }

    private List<Division> divisions() {
        return List.of(
            new Division("Dhaka", "BD-DHA", List.of("Dhaka", "Faridpur", "Gazipur", "Gopalganj", "Kishoreganj", "Madaripur", "Manikganj", "Munshiganj", "Narayanganj", "Narsingdi", "Rajbari", "Shariatpur", "Tangail")),
            new Division("Chattogram", "BD-CTG", List.of("Bandarban", "Brahmanbaria", "Chandpur", "Chattogram", "Cox's Bazar", "Cumilla", "Feni", "Khagrachhari", "Lakshmipur", "Noakhali", "Rangamati")),
            new Division("Rajshahi", "BD-RAJ", List.of("Bogura", "Joypurhat", "Naogaon", "Natore", "Chapai Nawabganj", "Pabna", "Rajshahi", "Sirajganj")),
            new Division("Khulna", "BD-KHU", List.of("Bagerhat", "Chuadanga", "Jashore", "Jhenaidah", "Khulna", "Kushtia", "Magura", "Meherpur", "Narail", "Satkhira")),
            new Division("Barishal", "BD-BAR", List.of("Barguna", "Barishal", "Bhola", "Jhalokati", "Patuakhali", "Pirojpur")),
            new Division("Sylhet", "BD-SYL", List.of("Habiganj", "Moulvibazar", "Sunamganj", "Sylhet")),
            new Division("Rangpur", "BD-RNG", List.of("Dinajpur", "Gaibandha", "Kurigram", "Lalmonirhat", "Nilphamari", "Panchagarh", "Rangpur", "Thakurgaon")),
            new Division("Mymensingh", "BD-MYM", List.of("Jamalpur", "Mymensingh", "Netrokona", "Sherpur"))
        );
    }
    private String slug(String value) { return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", ""); }
    private record Division(String name, String code, List<String> districts) {}
}
