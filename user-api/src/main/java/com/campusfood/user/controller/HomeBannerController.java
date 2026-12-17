package com.campusfood.user.controller;

import com.campusfood.user.dto.Banner;
import com.campusfood.user.service.HomeBannerService;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/v1/home-banners")
public class HomeBannerController {
    private final HomeBannerService banners;

    public HomeBannerController(HomeBannerService banners) {
        this.banners = banners;
    }

    @GetMapping
    public Map<String, List<Banner>> list() {
        return Map.of("rows", banners.list());
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable long id) {
        var image = banners.image(id);
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(image.mediaType())).body(image.bytes());
    }
}
