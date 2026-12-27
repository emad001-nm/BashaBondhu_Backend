package com.bashabondhu.publicapi;

import com.bashabondhu.publicapi.PublicHomepageService.HomepageMetaView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.cache.annotation.Cacheable;

@RestController
@RequestMapping("/api/v1/public")
public class PublicHomepageController {
    private final PublicHomepageService homepageService;

    public PublicHomepageController(PublicHomepageService homepageService) {
        this.homepageService = homepageService;
    }

    @GetMapping("/homepage-meta")
    @Cacheable(cacheNames = "public-homepage-meta")
    public HomepageMetaView homepageMeta() {
        return homepageService.homepageMeta();
    }
}
