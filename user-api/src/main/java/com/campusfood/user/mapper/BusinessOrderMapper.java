package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.BusinessOrder;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

/** business_order 表数据访问接口。 */
@Mapper
public interface BusinessOrderMapper extends BaseMapper<BusinessOrder> {
    default List<Map<String, Object>> lockBasicById(String orderId) {
        return selectMaps(Wrappers.<BusinessOrder>lambdaQuery()
                .select(BusinessOrder::getId, BusinessOrder::getMerchantId,
                        BusinessOrder::getFulfillStatus, BusinessOrder::getFulfillmentType)
                .eq(BusinessOrder::getId, orderId)
                .last("FOR UPDATE"));
    }

    default List<Map<String, Object>> lockPaymentIdById(String orderId) {
        return selectMaps(Wrappers.<BusinessOrder>lambdaQuery()
                .select(BusinessOrder::getPaymentId)
                .eq(BusinessOrder::getId, orderId)
                .last("FOR UPDATE"));
    }

    default List<Map<String, Object>> lockForCompleteRefund(String orderId) {
        return selectMaps(Wrappers.<BusinessOrder>lambdaQuery()
                .select(BusinessOrder::getPaidCents, BusinessOrder::getFoodCents,
                        BusinessOrder::getBoxFeeCents, BusinessOrder::getDeliveryCents,
                        BusinessOrder::getRefundedCents, BusinessOrder::getFoodRefundedCents,
                        BusinessOrder::getAccepted, BusinessOrder::getFulfillStatus)
                .eq(BusinessOrder::getId, orderId)
                .last("FOR UPDATE"));
    }

    default List<String> listIdsByPaymentIdOrdered(String paymentId) {
        return selectObjs(Wrappers.<BusinessOrder>lambdaQuery()
                .select(BusinessOrder::getId)
                .eq(BusinessOrder::getPaymentId, paymentId)
                .orderByAsc(BusinessOrder::getMerchantId))
                .stream().map(Object::toString).toList();
    }

    default List<String> listIdsByPaymentId(String paymentId) {
        return selectObjs(Wrappers.<BusinessOrder>lambdaQuery()
                .select(BusinessOrder::getId)
                .eq(BusinessOrder::getPaymentId, paymentId))
                .stream().map(Object::toString).toList();
    }

    default int markPaid(String orderId, String paymentStatus, long paidAt) {
        return update(null, Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getPaymentStatus, paymentStatus)
                .set(BusinessOrder::getFulfillStatus, "AWAITING_MERCHANT")
                .set(BusinessOrder::getSettlementStatus, "PENDING_SETTLEMENT")
                .set(BusinessOrder::getPaidAt, paidAt)
                .eq(BusinessOrder::getId, orderId)
                .eq(BusinessOrder::getPaymentStatus, "UNPAID"));
    }

    default int closeUnpaid(String orderId, long closedAt) {
        return update(null, Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getPaymentStatus, "CLOSED")
                .set(BusinessOrder::getFulfillStatus, "CLOSED")
                .set(BusinessOrder::getSettlementStatus, "CLOSED")
                .set(BusinessOrder::getClosedAt, closedAt)
                .eq(BusinessOrder::getId, orderId)
                .eq(BusinessOrder::getPaymentStatus, "UNPAID"));
    }

    default int updateFulfillStatus(String orderId, String fulfillStatus) {
        return update(null, Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getFulfillStatus, fulfillStatus)
                .eq(BusinessOrder::getId, orderId));
    }

    default int markCompleted(String orderId, String fulfillStatus, long completedAt) {
        return update(null, Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getFulfillStatus, fulfillStatus)
                .set(BusinessOrder::getCompletedAt, completedAt)
                .set(BusinessOrder::getSettlementStatus, "PENDING_SETTLEMENT")
                .eq(BusinessOrder::getId, orderId));
    }

    default int markPreparingWithPickupNumber(String orderId, LocalDate pickupDate, Long pickupNumber) {
        return update(null, Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getFulfillStatus, "PREPARING_FOOD")
                .set(BusinessOrder::getAccepted, true)
                .set(BusinessOrder::getPickupDate, pickupDate)
                .set(BusinessOrder::getPickupNumber, pickupNumber)
                .eq(BusinessOrder::getId, orderId));
    }

    default int flagPickupOverdue(String orderId, String waitingStatus, String interveneCode) {
        return update(null, Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getIntervene, true)
                .set(BusinessOrder::getInterveneCode, interveneCode)
                .set(BusinessOrder::getInterveneReason, null)
                .eq(BusinessOrder::getId, orderId)
                .eq(BusinessOrder::getFulfillStatus, waitingStatus)
                .eq(BusinessOrder::getIntervene, false));
    }

    default int updateRefundState(String orderId, String refundStatus, Boolean pendingRefund) {
        var wrapper = Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getRefundStatus, refundStatus)
                .eq(BusinessOrder::getId, orderId);
        if (pendingRefund != null) {
            wrapper.set(BusinessOrder::getPendingRefund, pendingRefund);
        }
        return update(null, wrapper);
    }

    default int updateRefundWithIntervention(String orderId, String refundStatus, Boolean pendingRefund,
                                             String interveneCode) {
        var wrapper = Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getRefundStatus, refundStatus)
                .set(BusinessOrder::getIntervene, true)
                .set(BusinessOrder::getInterveneCode, interveneCode)
                .set(BusinessOrder::getInterveneReason, null)
                .eq(BusinessOrder::getId, orderId);
        if (pendingRefund != null) {
            wrapper.set(BusinessOrder::getPendingRefund, pendingRefund);
        }
        return update(null, wrapper);
    }

    default int markMerchantEndedRefund(String orderId) {
        return update(null, Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getRefundStatus, "AFTER_SALE_ENDED")
                .eq(BusinessOrder::getId, orderId)
                .eq(BusinessOrder::getRefundStatus, "REFUND_REJECTED")
                .eq(BusinessOrder::getPendingRefund, false));
    }

    default int markWithdrawable(String orderId) {
        return update(null, Wrappers.<BusinessOrder>lambdaUpdate()
                .set(BusinessOrder::getSettlementStatus, "WITHDRAWABLE")
                .eq(BusinessOrder::getId, orderId));
    }
}
