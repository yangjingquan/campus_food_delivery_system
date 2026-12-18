package com.campusfood.user.service;

import com.campusfood.user.domain.dto.PaymentCredentials;
import java.time.Instant;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/** 微信支付 v3 API 通信与签名验签服务接口。 */
public interface IWechatPayService {
    String prepay(PaymentCredentials config, String id, String openid, long amount, Instant expiresAt);

    JsonNode query(PaymentCredentials config, String id);

    void close(PaymentCredentials config, String id);

    JsonNode refund(PaymentCredentials config, String transactionId, String refundId, long amount, long total);

    JsonNode queryRefund(PaymentCredentials config, String refundId);

    JsonNode transfer(PaymentCredentials config, Map<String, Object> payload);

    JsonNode queryTransfer(PaymentCredentials config, String bill);

    String encryptRecipient(PaymentCredentials config, String name);

    Map<String, String> parameters(PaymentCredentials config, String prepayId);

    JsonNode notification(PaymentCredentials config, String timestamp, String nonce, String serial,
                          String signature, String body);
}
