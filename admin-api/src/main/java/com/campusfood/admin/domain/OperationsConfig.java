package com.campusfood.admin.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** 锁定运营版本，并为旧客户端保留未提交的加收费和结算等待时长。 */
@TableName("operations_config")
public class OperationsConfig {
    @TableId
    private Long id;
    private Integer additionalMerchantFeeCents;
    private int merchantSettlementWaitMinutes;
    private int riderSettlementWaitMinutes;

    public Integer getAdditionalMerchantFeeCents() { return additionalMerchantFeeCents; }

    public Long getId() {
        return id;
    }

    public int getMerchantSettlementWaitMinutes() {
        return merchantSettlementWaitMinutes;
    }

    public int getRiderSettlementWaitMinutes() {
        return riderSettlementWaitMinutes;
    }
}
