package com.campusfood.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** refund_record 表实体映射。 */
@TableName("refund_record")
public class RefundRecord {
    @TableId
    private String id;
    private String orderId;
    private String paymentId;
    private String reason;
    private String type;
    private Long amountCents;
    private Long deliveryRefundCents;
    private String status;
    private String channelStatus;
    private String channelDetail;
    private String channelReason;
    private Long createdAt;
    private String operator;
    private String operatorCode;
    private String offlineChannel;
    private String offlineProof;
    private String offlineOperator;
    private Long offlineActualAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Long getAmountCents() { return amountCents; }
    public void setAmountCents(Long amountCents) { this.amountCents = amountCents; }
    public Long getDeliveryRefundCents() { return deliveryRefundCents; }
    public void setDeliveryRefundCents(Long deliveryRefundCents) { this.deliveryRefundCents = deliveryRefundCents; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getChannelStatus() { return channelStatus; }
    public void setChannelStatus(String channelStatus) { this.channelStatus = channelStatus; }
    public String getChannelDetail() { return channelDetail; }
    public void setChannelDetail(String channelDetail) { this.channelDetail = channelDetail; }
    public String getChannelReason() { return channelReason; }
    public void setChannelReason(String channelReason) { this.channelReason = channelReason; }
    public Long getCreatedAt() { return createdAt; }
    public void setCreatedAt(Long createdAt) { this.createdAt = createdAt; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public String getOperatorCode() { return operatorCode; }
    public void setOperatorCode(String operatorCode) { this.operatorCode = operatorCode; }
    public String getOfflineChannel() { return offlineChannel; }
    public void setOfflineChannel(String offlineChannel) { this.offlineChannel = offlineChannel; }
    public String getOfflineProof() { return offlineProof; }
    public void setOfflineProof(String offlineProof) { this.offlineProof = offlineProof; }
    public String getOfflineOperator() { return offlineOperator; }
    public void setOfflineOperator(String offlineOperator) { this.offlineOperator = offlineOperator; }
    public Long getOfflineActualAt() { return offlineActualAt; }
    public void setOfflineActualAt(Long offlineActualAt) { this.offlineActualAt = offlineActualAt; }
}
