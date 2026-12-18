package com.campusfood.merchant.controller;

import com.campusfood.merchant.common.utils.ServletAuthUtils;
import com.campusfood.merchant.domain.dto.CategoryRequest;
import com.campusfood.merchant.domain.vo.FoodCategoryVo;
import com.campusfood.merchant.domain.vo.PhotoVo;
import com.campusfood.merchant.service.IFoodCategoryService;
import com.campusfood.merchant.service.IProductService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 管理服务专用的商品和分类接口。 */
@RestController
@RequestMapping("/internal/v1/admin/products")
public class InternalProductCatalogController {
    private final IProductService products;
    private final IFoodCategoryService categories;

    @Value("${app.internal-api-key:}")
    private String internalApiKey;

    public InternalProductCatalogController(IProductService products, IFoodCategoryService categories) {
        this.products = products;
        this.categories = categories;
    }

    @GetMapping("/categories")
    public List<FoodCategoryVo> categories(HttpServletRequest request) {
        authorize(request);
        return categories.list();
    }

    @PostMapping("/categories")
    public ResponseEntity<Void> createCategory(HttpServletRequest request, @RequestBody CategoryRequest body) {
        authorize(request);
        categories.create(body.name());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<Void> renameCategory(HttpServletRequest request, @PathVariable long id,
            @RequestBody CategoryRequest body) {
        authorize(request);
        categories.rename(id, body.name());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Void> deleteCategory(HttpServletRequest request, @PathVariable long id) {
        authorize(request);
        categories.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public Map<String, Object> catalog(HttpServletRequest request,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String merchantId,
            @RequestParam(defaultValue = "") String availability,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        authorize(request);
        return products.adminCatalog(keyword, merchantId, availability, page, pageSize);
    }

    @PutMapping("/merchants/{merchantId}/order")
    public ResponseEntity<Void> reorder(HttpServletRequest request, @PathVariable String merchantId,
            @RequestBody Map<String, Object> body) {
        authorize(request);
        products.adminReorder(merchantId, body);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/photo")
    public ResponseEntity<byte[]> photo(HttpServletRequest request, @PathVariable String id) {
        authorize(request);
        PhotoVo photo = products.adminPhoto(id);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(photo.mediaType())).body(photo.data());
    }

    @PostMapping
    public Map<String, String> create(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        authorize(request);
        return products.adminSave(null, body);
    }

    @PutMapping("/{id}")
    public Map<String, String> edit(HttpServletRequest request, @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        authorize(request);
        return products.adminSave(id, body);
    }

    @PutMapping("/{id}/availability")
    public ResponseEntity<Void> availability(HttpServletRequest request, @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        authorize(request);
        products.adminAvailability(id, body);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(HttpServletRequest request, @PathVariable String id) {
        authorize(request);
        products.adminDelete(id);
        return ResponseEntity.noContent().build();
    }

    private void authorize(HttpServletRequest request) {
        ServletAuthUtils.verifyInternalKey(internalApiKey, ServletAuthUtils.internalApiKey(request));
    }
}
