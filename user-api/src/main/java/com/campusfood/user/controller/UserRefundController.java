package com.campusfood.user.controller;

import com.campusfood.user.common.utils.ServletAuthUtils;
import com.campusfood.user.service.IAuthService;
import com.campusfood.user.service.IRefundService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 用户售后退款申请与进度查询控制器。 */
@RestController
@RequestMapping("/api/user/v1")
public class UserRefundController {
    private final IAuthService authService;
    private final IRefundService refundService;

    public UserRefundController(IAuthService authService, IRefundService refundService) {
        this.authService = authService;
        this.refundService = refundService;
    }

    @PostMapping("/orders/{orderId}/aftersales")
    public Map<String, Object> requestRefund(@PathVariable String orderId, @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        return refundService.apply(requireUserId(request), orderId, body);
    }

    @GetMapping("/aftersales/{refundId}")
    public Map<String, Object> afterSale(@PathVariable String refundId, HttpServletRequest request) {
        return refundService.detail(requireUserId(request), refundId);
    }

    @GetMapping("/aftersales/{refundId}/photo")
    public ResponseEntity<byte[]> afterSalePhoto(@PathVariable String refundId, HttpServletRequest request) {
        var photo = refundService.userPhoto(requireUserId(request), refundId);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(photo.mediaType()))
            .cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .body(photo.data());
    }

    @PostMapping("/aftersales/{refundId}/intervene")
    public Map<String, Object> intervene(@PathVariable String refundId, HttpServletRequest request) {
        return refundService.intervene(requireUserId(request), refundId);
    }

    @PostMapping("/aftersales/{refundId}/close")
    public Map<String, Object> closeAfterSale(@PathVariable String refundId, HttpServletRequest request) {
        return refundService.endAfterSale(requireUserId(request), refundId);
    }

    private long requireUserId(HttpServletRequest request) {
        return authService.principal(ServletAuthUtils.bearerToken(request)).userId();
    }
}
