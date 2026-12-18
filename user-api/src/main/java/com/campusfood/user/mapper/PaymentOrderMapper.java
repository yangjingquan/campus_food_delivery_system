package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.PaymentOrder;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

/** payment_order 表数据访问接口。 */
@Mapper
public interface PaymentOrderMapper extends BaseMapper<PaymentOrder> {
    default List<Map<String, Object>> lockByUserAndRequestKey(long userId, String requestKey) {
        return selectMaps(Wrappers.<PaymentOrder>lambdaQuery()
                .select(PaymentOrder::getId, PaymentOrder::getRequestFingerprint)
                .eq(PaymentOrder::getUserId, userId)
                .eq(PaymentOrder::getRequestKey, requestKey)
                .last("FOR UPDATE"));
    }

    default Map<String, Object> findSummaryById(String paymentId) {
        List<Map<String, Object>> rows = selectMaps(Wrappers.<PaymentOrder>lambdaQuery()
                .select(PaymentOrder::getId, PaymentOrder::getAmountCents, PaymentOrder::getStatus,
                        PaymentOrder::getPaymentMode, PaymentOrder::getExpiresAt)
                .eq(PaymentOrder::getId, paymentId));
        return rows.isEmpty() ? null : rows.get(0);
    }

    default List<Map<String, Object>> findByIdAndUserId(String paymentId, long userId, boolean lock) {
        var wrapper = Wrappers.<PaymentOrder>lambdaQuery()
                .eq(PaymentOrder::getId, paymentId)
                .eq(PaymentOrder::getUserId, userId);
        if (lock) wrapper.last("FOR UPDATE");
        return selectMaps(wrapper);
    }

    default List<Map<String, Object>> lockById(String paymentId) {
        return selectMaps(Wrappers.<PaymentOrder>lambdaQuery()
                .eq(PaymentOrder::getId, paymentId)
                .last("FOR UPDATE"));
    }

    default List<Map<String, Object>> lockRefundFieldsById(String paymentId) {
        return selectMaps(Wrappers.<PaymentOrder>lambdaQuery()
                .select(PaymentOrder::getRefundCount, PaymentOrder::getLastRefundAt, PaymentOrder::getPaymentMode)
                .eq(PaymentOrder::getId, paymentId)
                .last("FOR UPDATE"));
    }

    default int setWechatConfigVersion(String paymentId, long version) {
        return update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .set(PaymentOrder::getWechatConfigVersion, version)
                .eq(PaymentOrder::getId, paymentId));
    }

    default int markWechatStarted(String paymentId) {
        return update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .set(PaymentOrder::getWechatStarted, true)
                .eq(PaymentOrder::getId, paymentId));
    }

    default int setPrepayId(String paymentId, String prepayId) {
        return update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .set(PaymentOrder::getPrepayId, prepayId)
                .eq(PaymentOrder::getId, paymentId));
    }

    default int markPaid(String paymentId, long paidAt, String transactionId) {
        return update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .set(PaymentOrder::getStatus, "PAYMENT_SUCCEEDED")
                .set(PaymentOrder::getPaidAt, paidAt)
                .set(PaymentOrder::getTransactionId, transactionId)
                .eq(PaymentOrder::getId, paymentId)
                .eq(PaymentOrder::getStatus, "UNPAID"));
    }

    default int closeUnpaid(String paymentId) {
        return update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .set(PaymentOrder::getStatus, "CLOSED")
                .eq(PaymentOrder::getId, paymentId)
                .eq(PaymentOrder::getStatus, "UNPAID"));
    }

    default int incrementRefundCount(String paymentId, long now) {
        return update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .setIncrBy(PaymentOrder::getRefundCount, 1)
                .set(PaymentOrder::getLastRefundAt, now)
                .eq(PaymentOrder::getId, paymentId));
    }

    default int setWechatRefundLastSubmitAt(String paymentId, long now) {
        return update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .set(PaymentOrder::getWechatRefundLastSubmitAt, now)
                .eq(PaymentOrder::getId, paymentId));
    }
}
