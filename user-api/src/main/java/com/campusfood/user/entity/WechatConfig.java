package com.campusfood.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** wechat_config 表实体映射。 */
@TableName("wechat_config")
public class WechatConfig {
    @TableId
    private Long id;
    private String userAppId;
    private String merchantAppId;
    private String riderAppId;
    private String merchantNo;
    private String serialNo;
    private String publicKeyId;
    private String paymentCallback;
    private Long userSecretId;
    private Long apiV3SecretId;
    private Long merchantPrivateSecretId;
    private Long wechatPublicSecretId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUserAppId() { return userAppId; }
    public void setUserAppId(String userAppId) { this.userAppId = userAppId; }
    public String getMerchantAppId() { return merchantAppId; }
    public void setMerchantAppId(String merchantAppId) { this.merchantAppId = merchantAppId; }
    public String getRiderAppId() { return riderAppId; }
    public void setRiderAppId(String riderAppId) { this.riderAppId = riderAppId; }
    public String getMerchantNo() { return merchantNo; }
    public void setMerchantNo(String merchantNo) { this.merchantNo = merchantNo; }
    public String getSerialNo() { return serialNo; }
    public void setSerialNo(String serialNo) { this.serialNo = serialNo; }
    public String getPublicKeyId() { return publicKeyId; }
    public void setPublicKeyId(String publicKeyId) { this.publicKeyId = publicKeyId; }
    public String getPaymentCallback() { return paymentCallback; }
    public void setPaymentCallback(String paymentCallback) { this.paymentCallback = paymentCallback; }
    public Long getUserSecretId() { return userSecretId; }
    public void setUserSecretId(Long userSecretId) { this.userSecretId = userSecretId; }
    public Long getApiV3SecretId() { return apiV3SecretId; }
    public void setApiV3SecretId(Long apiV3SecretId) { this.apiV3SecretId = apiV3SecretId; }
    public Long getMerchantPrivateSecretId() { return merchantPrivateSecretId; }
    public void setMerchantPrivateSecretId(Long merchantPrivateSecretId) { this.merchantPrivateSecretId = merchantPrivateSecretId; }
    public Long getWechatPublicSecretId() { return wechatPublicSecretId; }
    public void setWechatPublicSecretId(Long wechatPublicSecretId) { this.wechatPublicSecretId = wechatPublicSecretId; }
}
