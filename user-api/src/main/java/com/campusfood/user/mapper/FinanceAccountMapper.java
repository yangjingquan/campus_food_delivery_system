package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.FinanceAccount;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** finance_account 表余额原子更新与锁查询接口。 */
@Mapper
public interface FinanceAccountMapper extends BaseMapper<FinanceAccount> {
    default int credit(String accountId, long amount) {
        return update(null, Wrappers.<FinanceAccount>lambdaUpdate()
                .setIncrBy(FinanceAccount::getBalanceCents, amount)
                .eq(FinanceAccount::getId, accountId));
    }

    default int debit(String accountId, long amount) {
        return update(null, Wrappers.<FinanceAccount>lambdaUpdate()
                .setDecrBy(FinanceAccount::getBalanceCents, amount)
                .eq(FinanceAccount::getId, accountId));
    }

    default int creditPlatform(long amount) {
        return credit("SYSTEM_PLATFORM", amount);
    }

    default long findBalanceById(String accountId) {
        List<Object> values = selectObjs(Wrappers.<FinanceAccount>lambdaQuery()
                .select(FinanceAccount::getBalanceCents)
                .eq(FinanceAccount::getId, accountId));
        return ((Number) values.get(0)).longValue();
    }

    default List<String> lockRiderAccount(String riderId) {
        return selectObjs(Wrappers.<FinanceAccount>lambdaQuery()
                .select(FinanceAccount::getId)
                .eq(FinanceAccount::getId, riderId)
                .eq(FinanceAccount::getType, "RIDER")
                .last("FOR UPDATE"))
                .stream().map(Object::toString).toList();
    }

    default List<Long> lockMerchantBalance(String merchantId) {
        return selectObjs(Wrappers.<FinanceAccount>lambdaQuery()
                .select(FinanceAccount::getBalanceCents)
                .eq(FinanceAccount::getId, merchantId)
                .eq(FinanceAccount::getType, "MERCHANT")
                .last("FOR UPDATE"))
                .stream().map(v -> ((Number) v).longValue()).toList();
    }
}
