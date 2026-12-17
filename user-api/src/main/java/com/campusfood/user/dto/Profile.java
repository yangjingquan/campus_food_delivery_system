package com.campusfood.user.dto;

/** 用户个人资料响应。 */
public record Profile(long id, String displayName, boolean hasAvatar) {}
