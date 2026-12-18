package com.campusfood.merchant.controller;

import com.campusfood.merchant.common.utils.ServletAuthUtils;
import com.campusfood.merchant.service.IDomainClient;
import com.campusfood.merchant.service.IPrintingService;
import com.campusfood.merchant.service.ISessionService;
import com.campusfood.merchant.service.IStoreService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Base64;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 商户店铺档案、营业设置与打印设备控制器。 */
@RestController
@RequestMapping("/api/merchant/v1")
public class MerchantStoreController {
    private final ISessionService sessions;
    private final IStoreService stores;
    private final IDomainClient domain;
    private final IPrintingService printing;

    public MerchantStoreController(ISessionService sessions, IStoreService stores,
            IDomainClient domain, IPrintingService printing) {
        this.sessions = sessions;
        this.stores = stores;
        this.domain = domain;
        this.printing = printing;
    }

    @GetMapping("/profile")
    public Map<String, Object> profile(HttpServletRequest request) {
        return stores.profile(sessions.require(ServletAuthUtils.bearerToken(request)));
    }

    @PostMapping("/profile")
    public ResponseEntity<Void> submitProfile(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        stores.submit(sessions.require(ServletAuthUtils.bearerToken(request)), body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/profile/photo")
    public ResponseEntity<byte[]> photo(HttpServletRequest request) {
        var photo = stores.storePhoto(sessions.require(ServletAuthUtils.bearerToken(request)));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(photo.mediaType())).body(photo.data());
    }

    @GetMapping("/profile/ordering-code")
    public ResponseEntity<byte[]> orderingCode(HttpServletRequest request) {
        var image = domain.orderingCode(store(request));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType((String) image.get("mediaType")))
                .body(Base64.getDecoder().decode((String) image.get("content")));
    }

    @PutMapping("/profile/business-status")
    public ResponseEntity<Void> businessStatus(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        stores.businessStatus(store(request), body);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/profile/minimum-order")
    public ResponseEntity<Void> minimumOrder(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        stores.minimumOrder(store(request), body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/printer")
    public Map<String, Object> printer(HttpServletRequest request) {
        return printing.device(store(request));
    }

    @PostMapping("/printer/bind")
    public Map<String, Object> bindPrinter(HttpServletRequest request) {
        return printing.bind(store(request));
    }

    private String store(HttpServletRequest request) {
        return sessions.require(ServletAuthUtils.bearerToken(request)).approvedStore();
    }
}
