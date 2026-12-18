package com.campusfood.user.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 退款/售后复杂关联查询、锁行与原子更新接口。 */
@Mapper
public interface RefundMapper {
    List<Map<String, Object>> lockOrderForUserApply(@Param("orderId") String orderId, @Param("userId") long userId);

    Map<String, Object> lockOrderForPartialApprove(@Param("orderId") String orderId);

    int upsertOriginalOnlineFailure(@Param("refundId") String refundId, @Param("failure") Object failure);

    int markOfflineResolved(@Param("oldFailure") Object oldFailure,
                            @Param("operator") String operator,
                            @Param("channel") String channel,
                            @Param("proof") String proof,
                            @Param("offlineOperator") String offlineOperator,
                            @Param("actualAt") long actualAt,
                            @Param("refundId") String refundId);

    List<Map<String, Object>> listEventsByRefundId(@Param("refundId") String refundId);

    List<String> findWaitingRefundIds(@Param("paymentMode") String paymentMode, @Param("now") long now);

    List<String> findUnacceptedOrderIds(@Param("now") long now);

    List<String> lockMerchantRefundStatus(@Param("refundId") String refundId,
                                          @Param("orderId") String orderId,
                                          @Param("merchant") String merchant);

    List<Map<String, Object>> lockMerchantOrderForRefund(@Param("orderId") String orderId,
                                                         @Param("merchant") String merchant);

    List<Map<String, Object>> lockNegotiatedRefund(@Param("refundId") String refundId);

    int upsertRestoreStock(@Param("refundId") String refundId, @Param("restoreStock") boolean restoreStock);

    List<Map<String, Object>> lockOrderForTimeoutRefund(@Param("orderId") String orderId);

    List<String> findDueWechatRefundIds(@Param("now") long now);

    int applyCompletedRefundToOrder(@Param("amount") long amount,
                                    @Param("foodRefund") long foodRefund,
                                    @Param("now") long now,
                                    @Param("orderId") String orderId);

    int setFirstClosedAtIfNull(@Param("now") long now, @Param("orderId") String orderId);

    int markStockRestoredIfRequested(@Param("refundId") String refundId, @Param("orderId") String orderId);

    int restoreProductStock(@Param("quantity") int quantity, @Param("productId") String productId);

    List<Map<String, Object>> findOwnedRefund(@Param("refundId") String refundId,
                                              @Param("userId") long userId,
                                              @Param("lock") boolean lock);

    List<Map<String, Object>> findPublicDetail(@Param("refundId") String refundId);
}
