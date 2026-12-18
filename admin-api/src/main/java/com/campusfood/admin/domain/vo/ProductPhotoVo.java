package com.campusfood.admin.domain.vo;

/** 管理端读取的商品图片内容及媒体类型。 */
public record ProductPhotoVo(byte[] data, String mediaType) {
}
