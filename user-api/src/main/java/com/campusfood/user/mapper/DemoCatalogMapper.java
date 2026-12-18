package com.campusfood.user.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 本地演示目录数据初始化接口。 */
@Mapper
public interface DemoCatalogMapper {
    Integer countMerchantTable();

    int insertDemoMerchant(@Param("id") String id,
                           @Param("name") String name,
                           @Param("contact") String contact,
                           @Param("phone") String phone,
                           @Param("address") String address,
                           @Param("auditStatus") String auditStatus,
                           @Param("businessStatus") String businessStatus,
                           @Param("orderCount") int orderCount,
                           @Param("joinedAt") String joinedAt);

    int insertDemoProduct(@Param("id") String id,
                          @Param("merchantId") String merchantId,
                          @Param("name") String name,
                          @Param("description") String description,
                          @Param("category") String category,
                          @Param("priceCents") long priceCents,
                          @Param("stock") int stock,
                          @Param("artwork") String artwork,
                          @Param("color") String color,
                          @Param("displayOrder") int displayOrder);
}
