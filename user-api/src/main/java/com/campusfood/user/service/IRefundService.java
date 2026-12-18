package com.campusfood.user.service;

import com.campusfood.user.domain.vo.RefundPhotoVo;
import java.util.Map;

/** 订单退款与售后处理服务接口。 */
public interface IRefundService {
    Map<String, Object> apply(long userId, String orderId, Map<String, Object> body);

    Map<String, Object> merchantDecision(String refundId, String decision, String reason);

    Map<String, Object> intervene(long userId, String refundId);

    Map<String, Object> endAfterSale(long userId, String refundId);

    Map<String, Object> internalResult(String refundId, String outcome, String reason);

    Map<String, Object> confirmOffline(String refundId, Map<String, Object> body);

    Map<String, Object> detail(long userId, String refundId);

    void scheduledWork();

    void processWaitingRefunds();

    void escalateUnansweredRefunds();

    void autoRefundUnacceptedOrders();

    Map<String, Object> merchantDecisionInternal(String refundId, Map<String, Object> body);

    Map<String, Object> merchantOperation(String merchant, String orderId, Map<String, Object> body);

    void processWechatRefunds();

    RefundPhotoVo userPhoto(long userId, String refundId);
}
