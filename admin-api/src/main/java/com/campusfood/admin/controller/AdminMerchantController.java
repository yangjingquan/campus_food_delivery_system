package com.campusfood.admin.controller;

import com.campusfood.admin.service.IAdminService;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理员端商户信息查询控制器。 */
@RestController
@RequestMapping("/api/admin/v1/merchants")
public class AdminMerchantController {
    private final IAdminService service;

    public AdminMerchantController(IAdminService service) {
        this.service = service;
    }

    @GetMapping("/{id}/photo")
    public ResponseEntity<byte[]> merchantPhoto(@PathVariable String id,
                                                @RequestHeader(value = "Authorization", required = false) String authorization) {
        var photo = service.merchantPhoto(id, authorization);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType((String) photo.get("media_type")))
                .body((byte[]) photo.get("image_data"));
    }

    @GetMapping("/{id}/bindings")
    public ResponseEntity<Map<String, Object>> merchantMembers(@PathVariable String id,
                                                               @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.merchantMembers(id, authorization));
    }

    @GetMapping("/{id}/printer")
    public ResponseEntity<Map<String, Object>> merchantPrinter(@PathVariable String id,
                                                               @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.merchantPrinter(id, authorization));
    }

    @GetMapping("/{id}/pricing")
    public Map<String, Object> merchantPricing(@PathVariable String id,
                                               @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return service.merchantPricing(id, authorization);
    }
}
