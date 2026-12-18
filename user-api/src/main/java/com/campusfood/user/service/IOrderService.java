package com.campusfood.user.service;

import com.campusfood.domain.BusinessStates.OrderFilter;
import java.util.Map;

/** 用户下单、支付与订单查询服务接口。 */
public interface IOrderService {
    Map<String, Object> checkout(long userId, Map<String, Object> body);

    Map<String, Object> mockPayment(long userId, String paymentId);

    void beginWechatPayment(long userId, String id);

    Map<String, String> prepareWechatPayment(long userId, String id);

    Map<String, Object> syncPayment(long userId, String id);

    void wechatNotification(String timestamp, String nonce, String serial, String signature, String body);

    Map<String, Object> payment(long userId, String paymentId);

    Map<String, Object> list(long userId, OrderFilter filter, int page);

    Map<String, Object> detail(long userId, String orderId);

    boolean expireUnpaid(String paymentId, long now);

    void expireUnpaidOrders();

    void releaseReservations(String orderId);
}
