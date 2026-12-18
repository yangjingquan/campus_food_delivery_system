package com.campusfood.user.controller;

import com.campusfood.domain.BusinessStates.OrderFilter;
import com.campusfood.user.common.utils.ServletAuthUtils;
import com.campusfood.user.service.IAuthService;
import com.campusfood.user.service.IDeliveryService;
import com.campusfood.user.service.IOrderService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 用户下单、支付、订单列表与配送状态控制器。 */
@RestController
@RequestMapping("/api/user/v1")
public class UserOrderController {
    private final IAuthService authService;
    private final IOrderService orderService;
    private final IDeliveryService deliveryService;

    public UserOrderController(IAuthService authService, IOrderService orderService, IDeliveryService deliveryService) {
        this.authService = authService;
        this.orderService = orderService;
        this.deliveryService = deliveryService;
    }

    @PostMapping("/checkout")
    public Map<String, Object> checkout(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return orderService.checkout(requireUserId(request), body);
    }

    @PostMapping("/payments/{paymentId}/mock-success")
    public Map<String, Object> mockPayment(@PathVariable String paymentId, HttpServletRequest request) {
        return orderService.mockPayment(requireUserId(request), paymentId);
    }

    @PostMapping("/payments/{paymentId}/prepare")
    public Map<String, String> preparePayment(@PathVariable String paymentId, HttpServletRequest request) {
        long userId = requireUserId(request);
        orderService.beginWechatPayment(userId, paymentId);
        return orderService.prepareWechatPayment(userId, paymentId);
    }

    @PostMapping("/payments/{paymentId}/sync")
    public Map<String, Object> syncPayment(@PathVariable String paymentId, HttpServletRequest request) {
        return orderService.syncPayment(requireUserId(request), paymentId);
    }

    @PostMapping("/payments/wechat/notify")
    public ResponseEntity<Void> wechatPaymentNotification(
            @RequestHeader("Wechatpay-Timestamp") String timestamp, @RequestHeader("Wechatpay-Nonce") String nonce,
            @RequestHeader("Wechatpay-Serial") String serial, @RequestHeader("Wechatpay-Signature") String signature,
            @RequestBody String body) {
        orderService.wechatNotification(timestamp, nonce, serial, signature, body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/payments/{paymentId}")
    public Map<String, Object> payment(@PathVariable String paymentId, HttpServletRequest request) {
        return orderService.payment(requireUserId(request), paymentId);
    }

    @GetMapping("/orders")
    public Map<String, Object> orderList(@RequestParam(defaultValue = "ALL") OrderFilter status,
            @RequestParam(defaultValue = "1") int page, HttpServletRequest request) {
        return orderService.list(requireUserId(request), status, page);
    }

    @GetMapping("/orders/{orderId}")
    public Map<String, Object> order(@PathVariable String orderId, HttpServletRequest request) {
        return orderService.detail(requireUserId(request), orderId);
    }

    @GetMapping("/orders/{orderId}/location")
    public Map<String, Object> location(@PathVariable String orderId, HttpServletRequest request) {
        return deliveryService.userLocation(requireUserId(request), orderId);
    }

    @GetMapping("/orders/{orderId}/delivery-photo")
    public ResponseEntity<byte[]> deliveryPhoto(@PathVariable String orderId, HttpServletRequest request) {
        var photo = deliveryService.userDeliveryPhoto(requireUserId(request), orderId);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(photo.mediaType()))
            .cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .body(photo.data());
    }

    private long requireUserId(HttpServletRequest request) {
        return authService.principal(ServletAuthUtils.bearerToken(request)).userId();
    }
}
