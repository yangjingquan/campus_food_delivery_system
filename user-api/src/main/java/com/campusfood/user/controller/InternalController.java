package com.campusfood.user.controller;

import com.campusfood.user.common.utils.DeliveryProofUtils;
import com.campusfood.user.common.utils.ServletAuthUtils;
import com.campusfood.user.service.IDeliveryService;
import com.campusfood.user.service.IRefundService;
import com.campusfood.user.service.IStoreOrderingCodeService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 服务间内部调用控制器（需携带 X-Internal-Key）。 */
@RestController
@RequestMapping("/internal/v1")
public class InternalController {
    private final IDeliveryService deliveryService;
    private final IRefundService refundService;
    private final IStoreOrderingCodeService storeOrderingCodeService;

    public InternalController(IDeliveryService deliveryService, IRefundService refundService,
            IStoreOrderingCodeService storeOrderingCodeService) {
        this.deliveryService = deliveryService;
        this.refundService = refundService;
        this.storeOrderingCodeService = storeOrderingCodeService;
    }

    @GetMapping("/merchants/{merchant}/ordering-code")
    public Map<String, String> orderingCode(@PathVariable String merchant, HttpServletRequest request) {
        requireInternal(request);
        return storeOrderingCodeService.image(merchant);
    }

    @PostMapping("/merchants/{merchant}/orders/{orderId}/status")
    public Map<String, Object> merchantStatus(@PathVariable String merchant, @PathVariable String orderId,
            @RequestBody Map<String, String> body, HttpServletRequest request) {
        requireInternal(request);
        return deliveryService.merchantStatus(merchant, orderId, body.getOrDefault("action", ""));
    }

    @GetMapping("/merchants/{merchant}/orders/{orderId}/location")
    public Map<String, Object> merchantLocation(@PathVariable String merchant, @PathVariable String orderId,
            HttpServletRequest request) {
        requireInternal(request);
        return deliveryService.merchantLocation(merchant, orderId);
    }

    @PostMapping("/merchants/{merchant}/orders/{orderId}/refund")
    public Map<String, Object> merchantRefund(@PathVariable String merchant, @PathVariable String orderId,
            @RequestBody Map<String, Object> body, HttpServletRequest request) {
        requireInternal(request);
        return refundService.merchantOperation(merchant, orderId, body);
    }

    // 骑手服务鉴权后转发骑手编号，接口不经过小程序网关。
    @PostMapping("/delivery/pickup")
    public Map<String, Object> pickup(@RequestBody Map<String, String> body, HttpServletRequest request) {
        requireInternal(request);
        return deliveryService.pickup(body.get("token"), body.get("riderId"));
    }

    @PostMapping("/riders/{riderId}/pickup")
    public Map<String, Object> riderPickup(@PathVariable String riderId, @RequestBody Map<String, String> body,
                                           HttpServletRequest request) {
        requireInternal(request);
        return deliveryService.pickup(body.get("token"), riderId, true);
    }

    @PostMapping(value = "/riders/{riderId}/orders/{orderId}/complete", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public Map<String, Object> riderComplete(@PathVariable String riderId, @PathVariable String orderId,
                                             HttpServletRequest request) throws IOException {
        requireInternal(request);
        byte[] photo = request.getInputStream().readNBytes(DeliveryProofUtils.MAX_BYTES + 1);
        return deliveryService.riderComplete(riderId, orderId, photo);
    }

    @PostMapping("/riders/{riderId}/orders/{orderId}/location")
    public Map<String, Object> riderLocation(@PathVariable String riderId, @PathVariable String orderId,
                                             @RequestBody Map<String, Object> body, HttpServletRequest request) {
        requireInternal(request);
        return deliveryService.riderLocation(riderId, orderId, body);
    }

    @PostMapping("/orders/{orderId}/status")
    public Map<String, Object> updateStatus(@PathVariable String orderId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        requireInternal(request);
        return deliveryService.updateStatus(orderId, body);
    }

    @PostMapping("/orders/{orderId}/location")
    public Map<String, Object> updateLocation(@PathVariable String orderId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        requireInternal(request);
        return deliveryService.updateLocation(orderId, body);
    }

    @PostMapping("/aftersales/{refundId}/decision")
    public Map<String, Object> refundDecision(@PathVariable String refundId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        requireInternal(request);
        return refundService.merchantDecisionInternal(refundId, body);
    }

    @PostMapping("/aftersales/{refundId}/result")
    public Map<String, Object> refundResult(@PathVariable String refundId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        requireInternal(request);
        return refundService.internalResult(refundId, String.valueOf(body.getOrDefault("outcome", "")), String.valueOf(body.getOrDefault("reason", "")));
    }

    @PostMapping("/aftersales/{refundId}/offline-confirm")
    public Map<String, Object> offlineConfirm(@PathVariable String refundId, @RequestBody Map<String, Object> body, HttpServletRequest request) {
        requireInternal(request);
        return refundService.confirmOffline(refundId, body);
    }

    private void requireInternal(HttpServletRequest request) {
        deliveryService.requireInternalKey(ServletAuthUtils.internalApiKey(request));
    }
}
