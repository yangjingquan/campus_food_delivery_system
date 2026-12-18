package com.campusfood.admin.domain.vo;

/** 首页轮播图展示信息。 */
public record HomeBannerVo(long id, String name, String linkType, String linkUrl, int sortOrder, String imageVersion) {
}
