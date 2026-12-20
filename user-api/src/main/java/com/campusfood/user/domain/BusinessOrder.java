package com.campusfood.user.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDate;

/** business_order 表实体映射。 */
@TableName("business_order")
public class BusinessOrder {
    @TableId
    private String id;
    private String paymentId;
    private String merchantId;
    private String merchant;
    private String items;
    private Long foodCents;
    private Long boxFeeCents;
    private Long deliveryCents;
    private Long paidCents;
    private Long refundedCents;
    private Long foodRefundedCents;
    private String paymentStatus;
    private String fulfillStatus;
    private String refundStatus;
    private String settlementStatus;
    private Boolean accepted;
    private Boolean pendingRefund;
    private Boolean locking;
    private Integer paymentCount;
    private Long paidAt;
    private Long completedAt;
    private Long closedAt;
    private String fulfillmentType;
    private LocalDate pickupDate;
    private Long pickupNumber;
    private String rider;
    private Boolean intervene;
    private String interveneCode;
    private String interveneReason;
    private Long paymentLastRefundAt;
    private Long lastRefundAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
    public String getMerchantId() { return merchantId; }
    public void setMerchantId(String merchantId) { this.merchantId = merchantId; }
    public String getMerchant() { return merchant; }
    public void setMerchant(String merchant) { this.merchant = merchant; }
    public String getItems() { return items; }
    public void setItems(String items) { this.items = items; }
    public Long getBoxFeeCents() { return boxFeeCents; }
    public void setBoxFeeCents(Long value) { boxFeeCents = value; }
    public Long getFoodCents() { return foodCents; }
    public void setFoodCents(Long foodCents) { this.foodCents = foodCents; }
    public Long getDeliveryCents() { return deliveryCents; }
    public void setDeliveryCents(Long deliveryCents) { this.deliveryCents = deliveryCents; }
    public Long getPaidCents() { return paidCents; }
    public void setPaidCents(Long paidCents) { this.paidCents = paidCents; }
    public Long getRefundedCents() { return refundedCents; }
    public void setRefundedCents(Long refundedCents) { this.refundedCents = refundedCents; }
    public Long getFoodRefundedCents() { return foodRefundedCents; }
    public void setFoodRefundedCents(Long foodRefundedCents) { this.foodRefundedCents = foodRefundedCents; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getFulfillStatus() { return fulfillStatus; }
    public void setFulfillStatus(String fulfillStatus) { this.fulfillStatus = fulfillStatus; }
    public String getRefundStatus() { return refundStatus; }
    public void setRefundStatus(String refundStatus) { this.refundStatus = refundStatus; }
    public String getSettlementStatus() { return settlementStatus; }
    public void setSettlementStatus(String settlementStatus) { this.settlementStatus = settlementStatus; }
    public Boolean getAccepted() { return accepted; }
    public void setAccepted(Boolean accepted) { this.accepted = accepted; }
    public Boolean getPendingRefund() { return pendingRefund; }
    public void setPendingRefund(Boolean pendingRefund) { this.pendingRefund = pendingRefund; }
    public Boolean getLocking() { return locking; }
    public void setLocking(Boolean locking) { this.locking = locking; }
    public Integer getPaymentCount() { return paymentCount; }
    public void setPaymentCount(Integer paymentCount) { this.paymentCount = paymentCount; }
    public Long getPaidAt() { return paidAt; }
    public void setPaidAt(Long paidAt) { this.paidAt = paidAt; }
    public Long getCompletedAt() { return completedAt; }
    public void setCompletedAt(Long completedAt) { this.completedAt = completedAt; }
    public Long getClosedAt() { return closedAt; }
    public void setClosedAt(Long closedAt) { this.closedAt = closedAt; }
    public String getFulfillmentType() { return fulfillmentType; }
    public void setFulfillmentType(String fulfillmentType) { this.fulfillmentType = fulfillmentType; }
    public LocalDate getPickupDate() { return pickupDate; }
    public void setPickupDate(LocalDate pickupDate) { this.pickupDate = pickupDate; }
    public Long getPickupNumber() { return pickupNumber; }
    public void setPickupNumber(Long pickupNumber) { this.pickupNumber = pickupNumber; }
    public String getRider() { return rider; }
    public void setRider(String rider) { this.rider = rider; }
    public Boolean getIntervene() { return intervene; }
    public void setIntervene(Boolean intervene) { this.intervene = intervene; }
    public String getInterveneCode() { return interveneCode; }
    public void setInterveneCode(String interveneCode) { this.interveneCode = interveneCode; }
    public String getInterveneReason() { return interveneReason; }
    public void setInterveneReason(String interveneReason) { this.interveneReason = interveneReason; }
    public Long getPaymentLastRefundAt() { return paymentLastRefundAt; }
    public void setPaymentLastRefundAt(Long paymentLastRefundAt) { this.paymentLastRefundAt = paymentLastRefundAt; }
    public Long getLastRefundAt() { return lastRefundAt; }
    public void setLastRefundAt(Long lastRefundAt) { this.lastRefundAt = lastRefundAt; }
}
