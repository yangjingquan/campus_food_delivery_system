package com.campusfood.merchant.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商品、排序、图片与管理端目录数据访问接口。 */
@Mapper
public interface ProductMapper {
    List<Map<String, Object>> listMerchantProducts(@Param("merchantId") String merchantId);

    List<String> lockProductOrder(@Param("merchantId") String merchantId);

    int updateDisplayOrder(@Param("merchantId") String merchantId, @Param("productId") String productId,
            @Param("displayOrder") int displayOrder);

    Integer maxDisplayOrder(@Param("merchantId") String merchantId);

    Long countAdminCatalog(@Param("pattern") String pattern, @Param("merchantId") String merchantId,
            @Param("availability") String availability);

    List<Map<String, Object>> listAdminCatalog(@Param("pattern") String pattern, @Param("merchantId") String merchantId,
            @Param("availability") String availability, @Param("limit") int limit, @Param("offset") long offset);

    List<Map<String, Object>> findAdminPhoto(@Param("productId") String productId);

    List<Map<String, Object>> findMerchantPhoto(@Param("merchantId") String merchantId,
            @Param("productId") String productId);

    List<Map<String, Object>> listStockEvents(@Param("merchantId") String merchantId,
            @Param("productId") String productId);

    int updateProduct(@Param("name") String name, @Param("category") String category,
            @Param("description") String description, @Param("priceCents") long priceCents,
            @Param("boxFeeCents") Long boxFeeCents, @Param("stock") int stock, @Param("available") boolean available,
            @Param("displayOrder") Integer displayOrder, @Param("merchantId") String merchantId,
            @Param("id") String id);

    int saveOptions(@Param("merchantId") String merchantId, @Param("id") String id, @Param("groups") String groups);

    int upsertProductPhoto(@Param("productId") String productId, @Param("imageData") byte[] imageData,
            @Param("mediaType") String mediaType);

    int softDeleteProduct(@Param("id") String id);

    List<String> findOwner(@Param("id") String id);

    List<String> findApprovedStore(@Param("id") String id, @Param("exclusive") boolean exclusive);

    List<Map<String, Object>> findProductForCheck(@Param("merchantId") String merchantId,
            @Param("id") String id, @Param("lock") boolean lock);
}
