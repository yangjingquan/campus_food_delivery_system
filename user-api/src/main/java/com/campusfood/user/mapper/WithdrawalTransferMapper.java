package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.WithdrawalTransfer;
import org.apache.ibatis.annotations.Mapper;

/** withdrawal_transfer 表数据访问接口。 */
@Mapper
public interface WithdrawalTransferMapper extends BaseMapper<WithdrawalTransfer> {
    default int clearRetry(String withdrawalId) {
        return update(null, Wrappers.<WithdrawalTransfer>lambdaUpdate()
                .set(WithdrawalTransfer::getRetryRequested, false)
                .eq(WithdrawalTransfer::getWithdrawalId, withdrawalId)
                .eq(WithdrawalTransfer::getRetryRequested, true));
    }
}
