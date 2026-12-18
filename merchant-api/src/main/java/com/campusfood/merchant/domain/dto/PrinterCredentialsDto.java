package com.campusfood.merchant.domain.dto;

/** 商鹏云平台与商户设备解密后的凭据。 */
public record PrinterCredentialsDto(String appId, String appSecret, String sn, String pkey, String name) {
    @Override
    public String toString() {
        return "PrinterCredentials[redacted]";
    }
}
