package com.campusfood.merchant.common.utils;

import java.util.Base64;

/** 为商户端小票预览返回内联二维码图片。 */
public final class TicketQr {
    private TicketQr() {
    }

    public static String image(String code) {
        byte[] png = com.campusfood.domain.TicketQr.png(code);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(png);
    }
}
