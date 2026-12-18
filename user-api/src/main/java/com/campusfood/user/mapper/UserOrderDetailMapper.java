package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.UserOrderDetail;
import org.apache.ibatis.annotations.Mapper;

/** user_order_detail 表数据访问接口。 */
@Mapper
public interface UserOrderDetailMapper extends BaseMapper<UserOrderDetail> {
    default int recordArrival(String orderId, long arrivedAt, long batchAlertAt, Object batchRuleId) {
        return update(null, Wrappers.<UserOrderDetail>lambdaUpdate()
                .set(UserOrderDetail::getArrivedAt, arrivedAt)
                .set(UserOrderDetail::getBatchAlertAt, batchAlertAt)
                .set(UserOrderDetail::getBatchRuleId, batchRuleId instanceof Number n ? n.longValue() : null)
                .eq(UserOrderDetail::getOrderId, orderId)
                .isNull(UserOrderDetail::getArrivedAt));
    }

    default int recordPickup(String orderId, String riderId, long pickedUpAt, long commissionCents) {
        return update(null, Wrappers.<UserOrderDetail>lambdaUpdate()
                .set(UserOrderDetail::getPickupRiderId, riderId)
                .set(UserOrderDetail::getPickedUpAt, pickedUpAt)
                .set(UserOrderDetail::getRiderCommissionCents, commissionCents)
                .eq(UserOrderDetail::getOrderId, orderId));
    }

    default int recordMerchantSettled(String orderId, long settledCents, long settledAt) {
        return update(null, Wrappers.<UserOrderDetail>lambdaUpdate()
                .set(UserOrderDetail::getMerchantSettledCents, settledCents)
                .set(UserOrderDetail::getMerchantSettledAt, settledAt)
                .eq(UserOrderDetail::getOrderId, orderId));
    }

    default int recordRiderSettled(String orderId, long settledAt, long commissionCents) {
        return update(null, Wrappers.<UserOrderDetail>lambdaUpdate()
                .set(UserOrderDetail::getRiderSettledAt, settledAt)
                .set(UserOrderDetail::getRiderCommissionCents, commissionCents)
                .eq(UserOrderDetail::getOrderId, orderId));
    }
}
