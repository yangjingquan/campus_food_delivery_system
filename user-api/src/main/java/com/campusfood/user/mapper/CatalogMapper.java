package com.campusfood.user.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 目录、高峰时段与商户/商品图片关联查询接口。 */
@Mapper
public interface CatalogMapper {
    List<Map<String, Object>> listPeakPeriods(@Param("configId") Object configId);

    Boolean tableExists(@Param("tableName") String tableName);

    Map<String, Object> findProductPhoto(@Param("id") String id);

    Map<String, Object> findStorePhoto(@Param("id") String id);

    List<String> listCategories();

    List<Map<String, Object>> listCatalogRows(@Param("hasStorePhotoTable") boolean hasStorePhotoTable,
                                              @Param("hasProductPhotoTable") boolean hasProductPhotoTable,
                                              @Param("merchantId") String merchantId,
                                              @Param("term") String term,
                                              @Param("like") String like,
                                              @Param("category") String category);
}
