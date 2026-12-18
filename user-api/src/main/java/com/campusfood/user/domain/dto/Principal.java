package com.campusfood.user.domain.dto;

/** 已认证用户会话主体。 */
public record Principal(long userId, String displayName) {}
