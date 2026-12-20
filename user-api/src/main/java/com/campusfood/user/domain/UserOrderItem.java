package com.campusfood.user.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** user_order_item 表实体映射。 */
@TableName("user_order_item")
public class UserOrderItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderId;
    private String productId;
    private String nameSnapshot;
    private Long priceCents;
    private Long boxFeeCents;
    private Long basePriceCents;
    private String optionText;

    public Long getBasePriceCents() { return basePriceCents; }
    public void setBasePriceCents(Long value) { basePriceCents = value; }
    public String getOptionText() { return optionText; }
    public void setOptionText(String value) { optionText = value; }
    private Integer quantity;
    private Long amountCents;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public String getNameSnapshot() { return nameSnapshot; }
    public void setNameSnapshot(String nameSnapshot) { this.nameSnapshot = nameSnapshot; }
    public Long getBoxFeeCents() { return boxFeeCents; }
    public void setBoxFeeCents(Long value) { boxFeeCents = value; }
    public Long getPriceCents() { return priceCents; }
    public void setPriceCents(Long priceCents) { this.priceCents = priceCents; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public Long getAmountCents() { return amountCents; }
    public void setAmountCents(Long amountCents) { this.amountCents = amountCents; }
}
