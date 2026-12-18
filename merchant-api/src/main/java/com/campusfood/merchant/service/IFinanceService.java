package com.campusfood.merchant.service;

import java.util.List;
import java.util.Map;

/** 商户经营财务与提现记录服务接口。 */
public interface IFinanceService {
    Map<String, Object> summary(String merchant, int days, long identityId);

    List<Map<String, Object>> records(String merchant, String kind, long identityId);

    Map<String, Object> withdrawalConfirmation(String merchant, long identityId, String withdrawalId);
}
