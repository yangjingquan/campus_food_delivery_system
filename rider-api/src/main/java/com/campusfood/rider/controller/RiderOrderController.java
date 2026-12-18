package com.campusfood.rider.controller;

import com.campusfood.rider.common.utils.ServletAuthUtils;
import com.campusfood.rider.service.IDomainClient;
import com.campusfood.rider.service.IRiderIdentityService;
import com.campusfood.rider.service.IRiderOrderService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** 骑手领餐、配送订单、定位与送达确认控制器。 */
@RestController
@RequestMapping("/api/rider/v1")
public class RiderOrderController {
    private final IRiderIdentityService identities;
    private final IRiderOrderService orders;
    private final IDomainClient domain;

    public RiderOrderController(IRiderIdentityService identities, IRiderOrderService orders, IDomainClient domain) {
        this.identities = identities;
        this.orders = orders;
        this.domain = domain;
    }

    @PostMapping("/pickup")
    public Object pickup(HttpServletRequest request, @RequestBody Map<String, String> body) {
        return domain.pickup(approved(request), body.getOrDefault("token", ""));
    }

    @GetMapping("/orders")
    public Object orders(HttpServletRequest request,
                         @RequestParam(defaultValue = "active") String scope,
                         @RequestParam(defaultValue = "0") int offset) {
        return orders.list(approved(request), scope, offset);
    }

    @GetMapping("/orders/{id}")
    public Object detail(HttpServletRequest request, @PathVariable String id) {
        return orders.detail(approved(request), id);
    }

    @GetMapping("/orders/{id}/delivery-photo")
    public ResponseEntity<byte[]> deliveryPhoto(HttpServletRequest request, @PathVariable String id) {
        var photo = orders.deliveryPhoto(approved(request), id);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(photo.mediaType()))
            .cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .body(photo.data());
    }

    @PostMapping(value = "/orders/{id}/complete", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Object complete(HttpServletRequest request,
                           @PathVariable String id,
                           @RequestParam MultipartFile photo) throws IOException {
        String rider = approved(request);
        if (photo.isEmpty() || photo.getSize() > 4 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请上传 4 MB 以内的送达照片");
        }
        return domain.complete(rider, id, photo.getBytes());
    }

    @PostMapping("/orders/{id}/location")
    public Object location(HttpServletRequest request,
                           @PathVariable String id,
                           @RequestBody Map<String, Object> body) {
        return domain.location(approved(request), id, body);
    }

    private String approved(HttpServletRequest request) {
        return identities.approvedRider(identities.authenticate(ServletAuthUtils.bearerToken(request)));
    }
}
