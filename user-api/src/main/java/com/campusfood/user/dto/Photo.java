package com.campusfood.user.dto;

/** 目录或轮播图片二进制内容与媒体类型。 */
public record Photo(byte[] bytes, String mediaType) {}
