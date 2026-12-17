package com.campusfood.user.controller;

import com.campusfood.domain.BusinessStates.OrderFilter;
import com.campusfood.user.dto.NicknameRequest;
import com.campusfood.user.dto.Principal;
import com.campusfood.user.dto.Profile;
import com.campusfood.user.service.AddressService;
import com.campusfood.user.service.AuthService;
import com.campusfood.user.service.CatalogService;
import com.campusfood.user.service.DeliveryService;
import com.campusfood.user.service.OrderService;
import com.campusfood.user.service.ProfileService;
import com.campusfood.user.service.RefundService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/user/v1")
public class UserController {
    private final AuthService auth;
    private final ProfileService profiles;
    private final CatalogService catalog;
    private final AddressService addresses;
    private final OrderService orders;
    private final RefundService refunds;
    private final DeliveryService delivery;

    public UserController(AuthService auth, CatalogService catalog, AddressService addresses, OrderService orders,
            RefundService refunds, DeliveryService delivery, ProfileService profiles) {
        this.auth = auth;
        this.catalog = catalog;
        this.addresses = addresses;
        this.orders = orders;
        this.refunds = refunds;
        this.delivery = delivery;
        this.profiles = profiles;
    }

    @PostMapping("/auth/wechat")
    public Map<String, Object> login(@RequestBody Map<String, Object> body) {
        return auth.login(String.valueOf(body.getOrDefault("code", "")));
    }

    @PostMapping("/auth/logout")
    public Map<String, Object> logout(HttpServletRequest request) {
        auth.logout(bearerToken(request));
        return Map.of("ok", true);
    }

    @GetMapping("/me")
    public Profile me(HttpServletRequest request) {
        return profiles.get(requireUser(request).userId());
    }

    @PostMapping(path = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Profile updateProfile(HttpServletRequest request, @RequestParam(required = false) String displayName,
            @RequestParam(required = false) MultipartFile avatar) {
        return profiles.update(requireUser(request).userId(), displayName, avatar);
    }

    @PutMapping(path = "/me", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Profile updateNickname(HttpServletRequest request, @RequestBody NicknameRequest body) {
        return profiles.update(requireUser(request).userId(), body.displayName(), null);
    }

    @GetMapping("/me/avatar")
    public ResponseEntity<byte[]> avatar(HttpServletRequest request) {
        var avatar = profiles.avatar(requireUser(request).userId());
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(avatar.mediaType()))
            .cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .body(avatar.data());
    }

    @GetMapping("/config")
    public Map<String, Object> config() {
        return catalog.config();
    }

    @GetMapping("/catalog")
    public Map<String, Object> catalog(@RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "全部") String category,
            @RequestParam(defaultValue = "") String merchantId) {
        return Map.of("merchants", catalog.catalog(keyword, category, merchantId), "categories", catalog.categories());
    }

    @GetMapping("/catalog/{kind:merchants|products}/{id}/photo")
    public ResponseEntity<byte[]> catalogPhoto(@PathVariable String kind, @PathVariable String id) {
        var photo = catalog.photo("products".equals(kind), id);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(photo.mediaType()))
            .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
            .body(photo.bytes());
    }

    @GetMapping("/addresses")
    public Map<String, Object> addresses(HttpServletRequest request) {
        return Map.of("rows", addresses.list(requireUser(request).userId()));
    }

    @PostMapping("/addresses")
    public Map<String, Object> createAddress(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return addresses.create(requireUser(request).userId(), body);
    }

    @PutMapping("/addresses/{id}")
    public Map<String, Object> updateAddress(@PathVariable String id, @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        return addresses.update(requireUser(request).userId(), id, body);
    }

    @DeleteMapping("/addresses/{id}")
    public Map<String, Object> deleteAddress(@PathVariable String id, HttpServletRequest request) {
        addresses.delete(requireUser(request).userId(), id);
        return Map.of("ok", true);
    }

    @PostMapping("/checkout")
    public Map<String, Object> checkout(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        return orders.checkout(requireUser(request).userId(), body);
    }

    @PostMapping("/payments/{paymentId}/mock-success")
    public Map<String, Object> mockPayment(@PathVariable String paymentId, HttpServletRequest request) {
        return orders.mockPayment(requireUser(request).userId(), paymentId);
    }

    @PostMapping("/payments/{paymentId}/prepare")
    public Map<String, String> preparePayment(@PathVariable String paymentId, HttpServletRequest request) {
        long userId = requireUser(request).userId();
        orders.beginWechatPayment(userId, paymentId);
        return orders.prepareWechatPayment(userId, paymentId);
    }

    @PostMapping("/payments/{paymentId}/sync")
    public Map<String, Object> syncPayment(@PathVariable String paymentId, HttpServletRequest request) {
        return orders.syncPayment(requireUser(request).userId(), paymentId);
    }

    @PostMapping("/payments/wechat/notify")
    public ResponseEntity<Void> wechatPaymentNotification(
            @RequestHeader("Wechatpay-Timestamp") String timestamp, @RequestHeader("Wechatpay-Nonce") String nonce,
            @RequestHeader("Wechatpay-Serial") String serial, @RequestHeader("Wechatpay-Signature") String signature,
            @RequestBody String body) {
        orders.wechatNotification(timestamp, nonce, serial, signature, body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/payments/{paymentId}")
    public Map<String, Object> payment(@PathVariable String paymentId, HttpServletRequest request) {
        return orders.payment(requireUser(request).userId(), paymentId);
    }

    @GetMapping("/orders")
    public Map<String, Object> orderList(@RequestParam(defaultValue = "ALL") OrderFilter status,
            @RequestParam(defaultValue = "1") int page, HttpServletRequest request) {
        return orders.list(requireUser(request).userId(), status, page);
    }

    @GetMapping("/orders/{orderId}")
    public Map<String, Object> order(@PathVariable String orderId, HttpServletRequest request) {
        return orders.detail(requireUser(request).userId(), orderId);
    }

    @GetMapping("/orders/{orderId}/location")
    public Map<String, Object> location(@PathVariable String orderId, HttpServletRequest request) {
        return delivery.userLocation(requireUser(request).userId(), orderId);
    }

    @GetMapping("/orders/{orderId}/delivery-photo")
    public ResponseEntity<byte[]> deliveryPhoto(@PathVariable String orderId, HttpServletRequest request) {
        var photo = delivery.userDeliveryPhoto(requireUser(request).userId(), orderId);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(photo.mediaType()))
            .cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .body(photo.data());
    }

    @PostMapping("/orders/{orderId}/aftersales")
    public Map<String, Object> requestRefund(@PathVariable String orderId, @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        return refunds.apply(requireUser(request).userId(), orderId, body);
    }

    @GetMapping("/aftersales/{refundId}")
    public Map<String, Object> afterSale(@PathVariable String refundId, HttpServletRequest request) {
        return refunds.detail(requireUser(request).userId(), refundId);
    }

    @GetMapping("/aftersales/{refundId}/photo")
    public ResponseEntity<byte[]> afterSalePhoto(@PathVariable String refundId, HttpServletRequest request) {
        var photo = refunds.userPhoto(requireUser(request).userId(), refundId);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(photo.mediaType()))
            .cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .body(photo.data());
    }

    @PostMapping("/aftersales/{refundId}/intervene")
    public Map<String, Object> intervene(@PathVariable String refundId, HttpServletRequest request) {
        return refunds.intervene(requireUser(request).userId(), refundId);
    }

    @PostMapping("/aftersales/{refundId}/close")
    public Map<String, Object> closeAfterSale(@PathVariable String refundId, HttpServletRequest request) {
        return refunds.endAfterSale(requireUser(request).userId(), refundId);
    }

    private Principal requireUser(HttpServletRequest request) {
        return auth.principal(bearerToken(request));
    }

    private static String bearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ") || header.length() <= 7) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        return header.substring(7);
    }
}
