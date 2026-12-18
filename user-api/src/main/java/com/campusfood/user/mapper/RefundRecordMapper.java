package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.RefundRecord;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

/** refund_record 表数据访问接口。 */
@Mapper
public interface RefundRecordMapper extends BaseMapper<RefundRecord> {
    default List<Map<String, Object>> lockById(String refundId) {
        return selectMaps(Wrappers.<RefundRecord>lambdaQuery()
                .select(RefundRecord::getId, RefundRecord::getOrderId, RefundRecord::getPaymentId,
                        RefundRecord::getReason, RefundRecord::getType, RefundRecord::getAmountCents,
                        RefundRecord::getDeliveryRefundCents, RefundRecord::getStatus,
                        RefundRecord::getChannelStatus, RefundRecord::getChannelReason,
                        RefundRecord::getCreatedAt)
                .eq(RefundRecord::getId, refundId)
                .last("FOR UPDATE"));
    }

    default List<Map<String, Object>> lockForComplete(String refundId) {
        return selectMaps(Wrappers.<RefundRecord>lambdaQuery()
                .select(RefundRecord::getAmountCents, RefundRecord::getDeliveryRefundCents, RefundRecord::getType)
                .eq(RefundRecord::getId, refundId)
                .last("FOR UPDATE"));
    }

    default long countInFlightByOrderId(String orderId) {
        Long count = selectCount(Wrappers.<RefundRecord>lambdaQuery()
                .eq(RefundRecord::getOrderId, orderId)
                .in(RefundRecord::getStatus, List.of(
                        "AWAITING_MERCHANT_DECISION", "NEGOTIATING", "REFUND_PROCESSING",
                        "REFUND_VERIFYING", "REFUND_QUEUED", "PLATFORM_REVIEW")));
        return count == null ? 0L : count;
    }

    default List<String> findUnansweredIdsBefore(long deadline) {
        return selectObjs(Wrappers.<RefundRecord>lambdaQuery()
                .select(RefundRecord::getId)
                .eq(RefundRecord::getStatus, "AWAITING_MERCHANT_DECISION")
                .le(RefundRecord::getCreatedAt, deadline)
                .orderByAsc(RefundRecord::getCreatedAt)
                .last("LIMIT 50"))
                .stream().map(Object::toString).toList();
    }

    default int updateAmounts(String refundId, long amountCents, long deliveryRefundCents) {
        return update(null, Wrappers.<RefundRecord>lambdaUpdate()
                .set(RefundRecord::getAmountCents, amountCents)
                .set(RefundRecord::getDeliveryRefundCents, deliveryRefundCents)
                .eq(RefundRecord::getId, refundId));
    }

    default int updateStatusAndOperator(String refundId, String status, String operatorCode) {
        return update(null, Wrappers.<RefundRecord>lambdaUpdate()
                .set(RefundRecord::getStatus, status)
                .set(RefundRecord::getOperator, null)
                .set(RefundRecord::getOperatorCode, operatorCode)
                .eq(RefundRecord::getId, refundId));
    }

    default int updateStatusAndChannel(String refundId, String status, String channelStatus) {
        return update(null, Wrappers.<RefundRecord>lambdaUpdate()
                .set(RefundRecord::getStatus, status)
                .set(RefundRecord::getChannelStatus, channelStatus)
                .eq(RefundRecord::getId, refundId));
    }

    default int updateChannelStatus(String refundId, String channelStatus) {
        return update(null, Wrappers.<RefundRecord>lambdaUpdate()
                .set(RefundRecord::getChannelStatus, channelStatus)
                .eq(RefundRecord::getId, refundId));
    }

    default int updateStatusChannelReason(String refundId, String status, String channelStatus, String channelReason) {
        return update(null, Wrappers.<RefundRecord>lambdaUpdate()
                .set(RefundRecord::getStatus, status)
                .set(RefundRecord::getChannelStatus, channelStatus)
                .set(RefundRecord::getChannelReason, channelReason)
                .eq(RefundRecord::getId, refundId));
    }

    default int updateStatusChannelReasonAndOperator(String refundId, String status, String channelStatus,
                                                     String channelReason, String operatorCode) {
        return update(null, Wrappers.<RefundRecord>lambdaUpdate()
                .set(RefundRecord::getStatus, status)
                .set(RefundRecord::getChannelStatus, channelStatus)
                .set(RefundRecord::getChannelReason, channelReason)
                .set(RefundRecord::getOperator, null)
                .set(RefundRecord::getOperatorCode, operatorCode)
                .eq(RefundRecord::getId, refundId));
    }

    default int updateStatusChannelAndOperator(String refundId, String status, String channelStatus,
                                               String operatorCode) {
        return update(null, Wrappers.<RefundRecord>lambdaUpdate()
                .set(RefundRecord::getStatus, status)
                .set(RefundRecord::getChannelStatus, channelStatus)
                .set(RefundRecord::getOperator, null)
                .set(RefundRecord::getOperatorCode, operatorCode)
                .eq(RefundRecord::getId, refundId));
    }

    default int updateMerchantApproved(String refundId, String type, long amountCents, long deliveryRefundCents) {
        return update(null, Wrappers.<RefundRecord>lambdaUpdate()
                .set(RefundRecord::getType, type)
                .set(RefundRecord::getAmountCents, amountCents)
                .set(RefundRecord::getDeliveryRefundCents, deliveryRefundCents)
                .set(RefundRecord::getStatus, "REFUND_PROCESSING")
                .set(RefundRecord::getChannelStatus, "REFUND_SUBMISSION_PENDING")
                .set(RefundRecord::getOperator, null)
                .set(RefundRecord::getOperatorCode, "MERCHANT_ACTION")
                .eq(RefundRecord::getId, refundId));
    }

    default int markSucceeded(String refundId, long deliveryRefundCents, String channelStatus) {
        return update(null, Wrappers.<RefundRecord>lambdaUpdate()
                .set(RefundRecord::getStatus, "REFUND_SUCCEEDED")
                .set(RefundRecord::getDeliveryRefundCents, deliveryRefundCents)
                .set(RefundRecord::getChannelStatus, channelStatus)
                .set(RefundRecord::getChannelDetail, null)
                .set(RefundRecord::getChannelReason, null)
                .eq(RefundRecord::getId, refundId));
    }
}
