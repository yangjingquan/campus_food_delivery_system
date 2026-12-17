package com.campusfood.user.dto;

/** 用户售后凭证图片内容与媒体类型。 */
public record RefundPhoto(byte[] data, String mediaType) {}
