package com.campusfood.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** order_pricing_rule 表实体映射。 */
@TableName("order_pricing_rule")
public class OrderPricingRule {
    @TableId
    private String orderId;
    private String source;
    private Long version;
    private String feeMode;
    private Integer feeValue;
    private String foodMode;
    private Integer foodValue;
    private String deliveryMode;
    private Integer deliveryValue;

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public String getFeeMode() { return feeMode; }
    public void setFeeMode(String feeMode) { this.feeMode = feeMode; }
    public Integer getFeeValue() { return feeValue; }
    public void setFeeValue(Integer feeValue) { this.feeValue = feeValue; }
    public String getFoodMode() { return foodMode; }
    public void setFoodMode(String foodMode) { this.foodMode = foodMode; }
    public Integer getFoodValue() { return foodValue; }
    public void setFoodValue(Integer foodValue) { this.foodValue = foodValue; }
    public String getDeliveryMode() { return deliveryMode; }
    public void setDeliveryMode(String deliveryMode) { this.deliveryMode = deliveryMode; }
    public Integer getDeliveryValue() { return deliveryValue; }
    public void setDeliveryValue(Integer deliveryValue) { this.deliveryValue = deliveryValue; }
}
