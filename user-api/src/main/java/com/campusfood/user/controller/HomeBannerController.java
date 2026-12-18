package com.campusfood.user.controller;

import com.campusfood.user.domain.vo.BannerVo;
import com.campusfood.user.service.IHomeBannerService;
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

/** 首页轮播图控制器。 */
@RestController
@RequestMapping("/api/user/v1/home-banners")
public class HomeBannerController {
    private final IHomeBannerService homeBannerService;

    public HomeBannerController(IHomeBannerService homeBannerService) {
        this.homeBannerService = homeBannerService;
    }

    @GetMapping
    public Map<String, List<BannerVo>> list() {
        return Map.of("rows", homeBannerService.list());
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable long id) {
        var image = homeBannerService.image(id);
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(image.mediaType())).body(image.bytes());
    }
}
