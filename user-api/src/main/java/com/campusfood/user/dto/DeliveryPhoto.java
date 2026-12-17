package com.campusfood.user.dto;

/** 骑手送达凭证图片内容与媒体类型。 */
public record DeliveryPhoto(byte[] data, String mediaType) {}
