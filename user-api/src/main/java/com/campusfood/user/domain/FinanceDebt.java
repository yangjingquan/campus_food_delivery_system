package com.campusfood.user.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** finance_debt 表实体映射。 */
@TableName("finance_debt")
public class FinanceDebt {
    @TableId
    private String id;
    private String orderId;
    private String merchant;
    private String rider;
    private Long riderDueCents;
    private Long merchantBalanceCents;
    private Long platformAdvanceCents;
    private Long recoveredCents;
    private String note;
    private String merchantAccountId;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getMerchant() { return merchant; }
    public void setMerchant(String merchant) { this.merchant = merchant; }
    public String getRider() { return rider; }
    public void setRider(String rider) { this.rider = rider; }
    public Long getRiderDueCents() { return riderDueCents; }
    public void setRiderDueCents(Long riderDueCents) { this.riderDueCents = riderDueCents; }
    public Long getMerchantBalanceCents() { return merchantBalanceCents; }
    public void setMerchantBalanceCents(Long merchantBalanceCents) { this.merchantBalanceCents = merchantBalanceCents; }
    public Long getPlatformAdvanceCents() { return platformAdvanceCents; }
    public void setPlatformAdvanceCents(Long platformAdvanceCents) { this.platformAdvanceCents = platformAdvanceCents; }
    public Long getRecoveredCents() { return recoveredCents; }
    public void setRecoveredCents(Long recoveredCents) { this.recoveredCents = recoveredCents; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getMerchantAccountId() { return merchantAccountId; }
    public void setMerchantAccountId(String merchantAccountId) { this.merchantAccountId = merchantAccountId; }
}
