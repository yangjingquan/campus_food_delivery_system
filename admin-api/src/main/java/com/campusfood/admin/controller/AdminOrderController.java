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

/** 管理员端订单取餐码与结算快照控制器。 */
@RestController
@RequestMapping("/api/admin/v1/orders")
public class AdminOrderController {
    private final IAdminService service;

    public AdminOrderController(IAdminService service) {
        this.service = service;
    }

    @GetMapping(value = "/{id}/pickup-qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> pickupQr(@PathVariable String id,
                                           @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG).body(service.pickupQr(id, authorization));
    }

    @GetMapping("/{id}/settlement-snapshots")
    public Map<String, Object> settlementSnapshots(@PathVariable String id,
                                                   @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return service.settlementSnapshots(id, authorization);
    }
}
