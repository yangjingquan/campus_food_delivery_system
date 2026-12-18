package com.campusfood.user.mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 收餐地址列表、归属查询与关联旧订单坐标补齐。 */
@Mapper
public interface AddressMapper {
    List<Map<String, Object>> listByUserId(@Param("userId") long userId);

    Map<String, Object> findByIdAndUserId(@Param("id") String id, @Param("userId") long userId);

    int promoteLatestAsDefault(@Param("userId") long userId);

    int fillLegacyOrderCoordinates(@Param("latitude") BigDecimal latitude,
                                   @Param("longitude") BigDecimal longitude,
                                   @Param("userId") long userId,
                                   @Param("addressId") String addressId,
                                   @Param("building") String building,
                                   @Param("room") String room);
}
