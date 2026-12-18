package com.campusfood.admin.service;

import com.campusfood.admin.domain.dto.FoodCategoryRequest;
import com.campusfood.admin.domain.vo.ProductPhotoVo;
import java.util.List;
import java.util.Map;

/** 管理员商品目录与食品分类代理服务接口。 */
public interface IProductCatalogService {
    Map<String, Object> catalog(String authorization, String keyword, String merchantId,
                                String availability, int page, int pageSize);

    ProductPhotoVo photo(String authorization, String productId);

    List<Map<String, Object>> categories(String authorization);

    void createCategory(String authorization, FoodCategoryRequest body);

    void renameCategory(String authorization, long id, FoodCategoryRequest body);

    void deleteCategory(String authorization, long id);

    void saveProduct(String auth, String id, Map<String, Object> body);

    void reorder(String auth, String merchantId, Map<String, Object> body);

    void changeAvailability(String auth, String id, Map<String, Object> body);

    void deleteProduct(String auth, String id);
}
