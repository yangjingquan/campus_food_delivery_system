package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.DeliveryLocation;
import org.apache.ibatis.annotations.Mapper;

/** delivery_location 表数据访问接口。 */
@Mapper
public interface DeliveryLocationMapper extends BaseMapper<DeliveryLocation> {
    default int deleteByOrderId(String orderId) {
        return delete(Wrappers.<DeliveryLocation>lambdaQuery().eq(DeliveryLocation::getOrderId, orderId));
    }
}
