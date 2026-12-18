package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.FinanceDebt;
import org.apache.ibatis.annotations.Mapper;

/** finance_debt 表数据访问接口。 */
@Mapper
public interface FinanceDebtMapper extends BaseMapper<FinanceDebt> {
    default int addRecovered(String debtId, long recovered) {
        return update(null, Wrappers.<FinanceDebt>lambdaUpdate()
                .setIncrBy(FinanceDebt::getRecoveredCents, recovered)
                .eq(FinanceDebt::getId, debtId));
    }
}
