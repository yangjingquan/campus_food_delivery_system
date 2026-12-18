package com.campusfood.user.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;

/** user_order_detail 表实体映射。 */
@TableName("user_order_detail")
public class UserOrderDetail {
    @TableId
    private String orderId;
    private Long userId;
    private String paymentId;
    private String addressId;
    private String receiverName;
    private String phone;
    private String building;
    private String room;
    private Long operationsRuleId;
    private BigDecimal foodRateSnapshot;
    private BigDecimal destinationLatitude;
    private BigDecimal destinationLongitude;
    private String pickupAddress;
    private Integer merchantSettlementWaitMinutes;
    private Integer riderSettlementWaitMinutes;
    private String orderRemark;
    private String tablewareNote;
    private Long arrivedAt;
    private Long batchAlertAt;
    private Long batchRuleId;
    private String pickupRiderId;
    private Long pickedUpAt;
    private Long riderCommissionCents;
    private Long firstClosedAt;
    private Long merchantSettledCents;
    private Long merchantSettledAt;
    private Long riderSettledAt;
    private Boolean stockRestored;

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }
    public String getAddressId() { return addressId; }
    public void setAddressId(String addressId) { this.addressId = addressId; }
    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getBuilding() { return building; }
    public void setBuilding(String building) { this.building = building; }
    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }
    public Long getOperationsRuleId() { return operationsRuleId; }
    public void setOperationsRuleId(Long operationsRuleId) { this.operationsRuleId = operationsRuleId; }
    public BigDecimal getFoodRateSnapshot() { return foodRateSnapshot; }
    public void setFoodRateSnapshot(BigDecimal foodRateSnapshot) { this.foodRateSnapshot = foodRateSnapshot; }
    public BigDecimal getDestinationLatitude() { return destinationLatitude; }
    public void setDestinationLatitude(BigDecimal destinationLatitude) { this.destinationLatitude = destinationLatitude; }
    public BigDecimal getDestinationLongitude() { return destinationLongitude; }
    public void setDestinationLongitude(BigDecimal destinationLongitude) { this.destinationLongitude = destinationLongitude; }
    public String getPickupAddress() { return pickupAddress; }
    public void setPickupAddress(String pickupAddress) { this.pickupAddress = pickupAddress; }
    public Integer getMerchantSettlementWaitMinutes() { return merchantSettlementWaitMinutes; }
    public void setMerchantSettlementWaitMinutes(Integer merchantSettlementWaitMinutes) { this.merchantSettlementWaitMinutes = merchantSettlementWaitMinutes; }
    public Integer getRiderSettlementWaitMinutes() { return riderSettlementWaitMinutes; }
    public void setRiderSettlementWaitMinutes(Integer riderSettlementWaitMinutes) { this.riderSettlementWaitMinutes = riderSettlementWaitMinutes; }
    public String getOrderRemark() { return orderRemark; }
    public void setOrderRemark(String orderRemark) { this.orderRemark = orderRemark; }
    public String getTablewareNote() { return tablewareNote; }
    public void setTablewareNote(String tablewareNote) { this.tablewareNote = tablewareNote; }
    public Long getArrivedAt() { return arrivedAt; }
    public void setArrivedAt(Long arrivedAt) { this.arrivedAt = arrivedAt; }
    public Long getBatchAlertAt() { return batchAlertAt; }
    public void setBatchAlertAt(Long batchAlertAt) { this.batchAlertAt = batchAlertAt; }
    public Long getBatchRuleId() { return batchRuleId; }
    public void setBatchRuleId(Long batchRuleId) { this.batchRuleId = batchRuleId; }
    public String getPickupRiderId() { return pickupRiderId; }
    public void setPickupRiderId(String pickupRiderId) { this.pickupRiderId = pickupRiderId; }
    public Long getPickedUpAt() { return pickedUpAt; }
    public void setPickedUpAt(Long pickedUpAt) { this.pickedUpAt = pickedUpAt; }
    public Long getRiderCommissionCents() { return riderCommissionCents; }
    public void setRiderCommissionCents(Long riderCommissionCents) { this.riderCommissionCents = riderCommissionCents; }
    public Long getFirstClosedAt() { return firstClosedAt; }
    public void setFirstClosedAt(Long firstClosedAt) { this.firstClosedAt = firstClosedAt; }
    public Long getMerchantSettledCents() { return merchantSettledCents; }
    public void setMerchantSettledCents(Long merchantSettledCents) { this.merchantSettledCents = merchantSettledCents; }
    public Long getMerchantSettledAt() { return merchantSettledAt; }
    public void setMerchantSettledAt(Long merchantSettledAt) { this.merchantSettledAt = merchantSettledAt; }
    public Long getRiderSettledAt() { return riderSettledAt; }
    public void setRiderSettledAt(Long riderSettledAt) { this.riderSettledAt = riderSettledAt; }
    public Boolean getStockRestored() { return stockRestored; }
    public void setStockRestored(Boolean stockRestored) { this.stockRestored = stockRestored; }
}
