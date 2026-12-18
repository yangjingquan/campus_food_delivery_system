package com.campusfood.merchant.domain.vo;

/** 店铺、商品或售后凭证图片二进制视图对象。 */
public record PhotoVo(byte[] data, String mediaType) {
}
