package com.campusfood.admin.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** merchant_pricing_rule 表的 MyBatis-Plus 映射。 */
@TableName("merchant_pricing_rule")
public class MerchantPricingRule {
    @TableId(type = IdType.INPUT)
    private String merchantId;
    private Long version;
    private Boolean enabled;
    private String feeMode;
    private Integer feeValue;
    private String foodMode;
    private Integer foodValue;
    private String deliveryMode;
    private Integer deliveryValue;
    private String updatedBy;

    public String getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(String merchantId) {
        this.merchantId = merchantId;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public String getFeeMode() {
        return feeMode;
    }

    public void setFeeMode(String feeMode) {
        this.feeMode = feeMode;
    }

    public Integer getFeeValue() {
        return feeValue;
    }

    public void setFeeValue(Integer feeValue) {
        this.feeValue = feeValue;
    }

    public String getFoodMode() {
        return foodMode;
    }

    public void setFoodMode(String foodMode) {
        this.foodMode = foodMode;
    }

    public Integer getFoodValue() {
        return foodValue;
    }

    public void setFoodValue(Integer foodValue) {
        this.foodValue = foodValue;
    }

    public String getDeliveryMode() {
        return deliveryMode;
    }

    public void setDeliveryMode(String deliveryMode) {
        this.deliveryMode = deliveryMode;
    }

    public Integer getDeliveryValue() {
        return deliveryValue;
    }

    public void setDeliveryValue(Integer deliveryValue) {
        this.deliveryValue = deliveryValue;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }
}
