package com.campusfood.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.sql.Timestamp;

/** payment_order 表实体映射。 */
@TableName("payment_order")
public class PaymentOrder {
    @TableId
    private String id;
    private Long userId;
    private String requestKey;
    private String requestFingerprint;
    private Long amountCents;
    private String status;
    private String paymentMode;
    private Timestamp expiresAt;
    private Long wechatConfigVersion;
    private Boolean wechatStarted;
    private String prepayId;
    private Long paidAt;
    private String transactionId;
    private Integer refundCount;
    private Long lastRefundAt;
    private Long wechatRefundLastSubmitAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getRequestKey() { return requestKey; }
    public void setRequestKey(String requestKey) { this.requestKey = requestKey; }
    public String getRequestFingerprint() { return requestFingerprint; }
    public void setRequestFingerprint(String requestFingerprint) { this.requestFingerprint = requestFingerprint; }
    public Long getAmountCents() { return amountCents; }
    public void setAmountCents(Long amountCents) { this.amountCents = amountCents; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }
    public Timestamp getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Timestamp expiresAt) { this.expiresAt = expiresAt; }
    public Long getWechatConfigVersion() { return wechatConfigVersion; }
    public void setWechatConfigVersion(Long wechatConfigVersion) { this.wechatConfigVersion = wechatConfigVersion; }
    public Boolean getWechatStarted() { return wechatStarted; }
    public void setWechatStarted(Boolean wechatStarted) { this.wechatStarted = wechatStarted; }
    public String getPrepayId() { return prepayId; }
    public void setPrepayId(String prepayId) { this.prepayId = prepayId; }
    public Long getPaidAt() { return paidAt; }
    public void setPaidAt(Long paidAt) { this.paidAt = paidAt; }
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public Integer getRefundCount() { return refundCount; }
    public void setRefundCount(Integer refundCount) { this.refundCount = refundCount; }
    public Long getLastRefundAt() { return lastRefundAt; }
    public void setLastRefundAt(Long lastRefundAt) { this.lastRefundAt = lastRefundAt; }
    public Long getWechatRefundLastSubmitAt() { return wechatRefundLastSubmitAt; }
    public void setWechatRefundLastSubmitAt(Long wechatRefundLastSubmitAt) { this.wechatRefundLastSubmitAt = wechatRefundLastSubmitAt; }
}
