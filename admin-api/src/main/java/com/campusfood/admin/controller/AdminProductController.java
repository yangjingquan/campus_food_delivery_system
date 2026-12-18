package com.campusfood.admin.controller;

import com.campusfood.admin.domain.vo.ProductPhotoVo;
import com.campusfood.admin.service.IProductCatalogService;
import java.util.Map;
import org.springframework.http.CacheControl;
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

/** 管理员端商户商品接口。 */
@RestController
@RequestMapping("/api/admin/v1/products")
public class AdminProductController {
    private final IProductCatalogService products;

    public AdminProductController(IProductCatalogService products) {
        this.products = products;
    }

    @GetMapping
    public Map<String, Object> catalog(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String merchantId,
            @RequestParam(defaultValue = "") String availability,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return products.catalog(authorization, keyword, merchantId, availability, page, pageSize);
    }

    @PutMapping("/merchants/{merchantId}/order")
    public ResponseEntity<Void> reorder(@RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable String merchantId, @RequestBody Map<String, Object> body) {
        products.reorder(auth, merchantId, body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/photo")
    public ResponseEntity<byte[]> photo(@PathVariable String id,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        ProductPhotoVo photo = products.photo(authorization, id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(photo.mediaType())).body(photo.data());
    }

    @PostMapping
    public ResponseEntity<Void> create(@RequestHeader(value = "Authorization", required = false) String auth,
            @RequestBody Map<String, Object> body) {
        products.saveProduct(auth, null, body);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> edit(@RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable String id, @RequestBody Map<String, Object> body) {
        products.saveProduct(auth, id, body);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/availability")
    public ResponseEntity<Void> availability(@RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable String id, @RequestBody Map<String, Object> body) {
        products.changeAvailability(auth, id, body);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@RequestHeader(value = "Authorization", required = false) String auth,
            @PathVariable String id) {
        products.deleteProduct(auth, id);
        return ResponseEntity.noContent().build();
    }
}
