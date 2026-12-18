package com.campusfood.rider.domain.dto;

/** 骑手提现申请请求体。 */
public record WithdrawalRequest(long amountCents, String requestKey) {
}
