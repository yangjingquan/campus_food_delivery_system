package com.campusfood.merchant.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.sql.Timestamp;

/** merchant_pickup_ticket 表实体映射。 */
@TableName("merchant_pickup_ticket")
public class MerchantPickupTicket {
    @TableId
    private String orderId;
    private String token;
    private Timestamp createdAt;

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
