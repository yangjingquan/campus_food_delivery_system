package com.campusfood.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.merchant.domain.FinanceAccount;
import org.apache.ibatis.annotations.Mapper;

/** 财务账户单表数据访问接口。 */
@Mapper
public interface FinanceAccountMapper extends BaseMapper<FinanceAccount> {
    default int updateMerchantName(String merchantId, String name) {
        return update(null, Wrappers.<FinanceAccount>lambdaUpdate()
                .set(FinanceAccount::getName, name)
                .eq(FinanceAccount::getId, merchantId)
                .eq(FinanceAccount::getType, "MERCHANT"));
    }
}
