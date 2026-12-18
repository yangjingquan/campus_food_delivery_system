package com.campusfood.merchant.controller;

import com.campusfood.merchant.common.utils.ServletAuthUtils;
import com.campusfood.merchant.service.IProductService;
import com.campusfood.merchant.service.ISessionService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 商户商品与库存管理控制器。 */
@RestController
@RequestMapping("/api/merchant/v1")
public class MerchantProductController {
    private final ISessionService sessions;
    private final IProductService products;

    public MerchantProductController(ISessionService sessions, IProductService products) {
        this.sessions = sessions;
        this.products = products;
    }

    @GetMapping("/products")
    public List<Map<String, Object>> products(HttpServletRequest request) {
        return products.list(store(request));
    }

    @PostMapping("/products")
    public Map<String, String> createProduct(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        return products.save(store(request), null, body);
    }

    @PutMapping("/products/display-order")
    public ResponseEntity<Void> reorderProducts(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        products.reorder(store(request), body);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/products/{id}")
    public Map<String, String> editProduct(HttpServletRequest request, @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        return products.save(store(request), id, body);
    }

    @PutMapping("/products/{id}/availability")
    public ResponseEntity<Void> availability(HttpServletRequest request, @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        products.availability(store(request), id, body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/products/{id}/photo")
    public ResponseEntity<byte[]> productPhoto(HttpServletRequest request, @PathVariable String id) {
        var photo = products.photo(store(request), id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(photo.mediaType())).body(photo.data());
    }

    @GetMapping("/products/{id}/stock-events")
    public List<Map<String, Object>> stockHistory(HttpServletRequest request, @PathVariable String id) {
        return products.history(store(request), id);
    }

    private String store(HttpServletRequest request) {
        return sessions.require(ServletAuthUtils.bearerToken(request)).approvedStore();
    }
}
