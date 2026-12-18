package com.campusfood.merchant.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** merchant_store_photo 表实体映射。 */
@TableName("merchant_store_photo")
public class MerchantStorePhoto {
    @TableId
    private String merchantId;
    private byte[] imageData;
    private String mediaType;

    public String getMerchantId() { return merchantId; }
    public void setMerchantId(String merchantId) { this.merchantId = merchantId; }
    public byte[] getImageData() { return imageData; }
    public void setImageData(byte[] imageData) { this.imageData = imageData; }
    public String getMediaType() { return mediaType; }
    public void setMediaType(String mediaType) { this.mediaType = mediaType; }
}
