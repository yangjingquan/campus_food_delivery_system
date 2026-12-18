package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.RiderDeliveryProof;
import org.apache.ibatis.annotations.Mapper;

/** rider_delivery_proof 表数据访问接口。 */
@Mapper
public interface RiderDeliveryProofMapper extends BaseMapper<RiderDeliveryProof> {
    default boolean existsByOrderId(String orderId) {
        Long count = selectCount(Wrappers.<RiderDeliveryProof>lambdaQuery()
                .eq(RiderDeliveryProof::getOrderId, orderId));
        return count != null && count > 0;
    }
}
