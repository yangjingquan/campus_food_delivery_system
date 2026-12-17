package com.campusfood.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** withdrawal_transfer 表条件构造器字段映射。 */
@TableName("withdrawal_transfer")
public class WithdrawalTransfer {
    @TableId
    private String withdrawalId;
    private Boolean retryRequested;

    public String getWithdrawalId() { return withdrawalId; }
    public void setWithdrawalId(String withdrawalId) { this.withdrawalId = withdrawalId; }
    public Boolean getRetryRequested() { return retryRequested; }
    public void setRetryRequested(Boolean retryRequested) { this.retryRequested = retryRequested; }
}
