package com.campusfood.user.controller;

import com.campusfood.user.service.ICatalogService;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 平台运营配置与商户商品目录控制器。 */
@RestController
@RequestMapping("/api/user/v1")
public class UserCatalogController {
    private final ICatalogService catalogService;

    public UserCatalogController(ICatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/config")
    public Map<String, Object> config() {
        return catalogService.config();
    }

    @GetMapping("/catalog")
    public Map<String, Object> catalog(@RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "全部") String category,
            @RequestParam(defaultValue = "") String merchantId) {
        return Map.of("merchants", catalogService.catalog(keyword, category, merchantId),
                "categories", catalogService.categories());
    }

    @GetMapping("/catalog/{kind:merchants|products}/{id}/photo")
    public ResponseEntity<byte[]> catalogPhoto(@PathVariable String kind, @PathVariable String id) {
        var photo = catalogService.photo("products".equals(kind), id);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(photo.mediaType()))
            .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
            .body(photo.bytes());
    }
}
