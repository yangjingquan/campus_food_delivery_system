package com.campusfood.admin.controller;

import com.campusfood.admin.service.IAdminService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 管理员端骑手资料查询控制器。 */
@RestController
@RequestMapping("/api/admin/v1/riders")
public class AdminRiderController {
    private final IAdminService service;

    public AdminRiderController(IAdminService service) {
        this.service = service;
    }

    @GetMapping("/{id}/student-card")
    public ResponseEntity<byte[]> riderStudentCard(@PathVariable String id,
                                                   @RequestHeader(value = "Authorization", required = false) String authorization) {
        var photo = service.riderStudentCard(id, authorization);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType((String) photo.get("media_type")))
                .body((byte[]) photo.get("image_data"));
    }
}
