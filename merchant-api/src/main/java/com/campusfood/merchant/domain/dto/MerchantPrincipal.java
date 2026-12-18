package com.campusfood.merchant.domain.dto;

import com.campusfood.domain.BusinessStates.Audit;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 已认证商户会话主体。 */
public record MerchantPrincipal(long id, String merchantId, String auditStatus) {
    public String approvedStore() {
        if (!Audit.APPROVED.is(auditStatus)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "店铺通过审核后可使用该功能");
        }
        return merchantId;
    }
}
