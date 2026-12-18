package com.campusfood.rider.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.rider.domain.FinanceAccount;
import org.apache.ibatis.annotations.Mapper;

/** finance_account 表数据访问接口。 */
@Mapper
public interface FinanceAccountMapper extends BaseMapper<FinanceAccount> {
    default int updateName(String id, String name) {
        return update(null, Wrappers.<FinanceAccount>lambdaUpdate()
                .set(FinanceAccount::getName, name)
                .eq(FinanceAccount::getId, id));
    }
}
