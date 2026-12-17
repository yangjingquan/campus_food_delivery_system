package com.campusfood.user.dto;

/** 用户头像二进制内容与媒体类型。 */
public record Avatar(byte[] data, String mediaType) {}
