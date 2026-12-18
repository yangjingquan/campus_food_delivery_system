package com.campusfood.admin.service;

import java.util.Map;

/** 提现申请、审核、重试及渠道结果处理服务接口。 */
public interface IWithdrawalService {
    Map<String, Object> request(Map<?, ?> payload);

    Map<String, Object> review(Map<?, ?> payload, String actor);

    Map<String, Object> retry(Map<?, ?> payload, String actor);

    Map<String, Object> returnUnidentifiedMerchantWithdrawal(Map<?, ?> payload, String actor);

    Map<String, Object> prepareTransfer(String id);

    Map<String, Object> transferResult(String id, Map<?, ?> payload);

    Map<String, Object> returnBelowMinimum(String id, Map<?, ?> payload);
}
