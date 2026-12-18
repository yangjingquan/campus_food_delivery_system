package com.campusfood.admin.domain.vo;

/** 管理员密码传输一次性加密挑战。 */
public record PasswordChallengeVo(String challengeId, String publicKey) {
}
