package com.campusfood.merchant.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** merchant_product_photo 表实体映射。 */
@TableName("merchant_product_photo")
public class MerchantProductPhoto {
    @TableId
    private String productId;
    private byte[] imageData;
    private String mediaType;

    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public byte[] getImageData() { return imageData; }
    public void setImageData(byte[] imageData) { this.imageData = imageData; }
    public String getMediaType() { return mediaType; }
    public void setMediaType(String mediaType) { this.mediaType = mediaType; }
}
