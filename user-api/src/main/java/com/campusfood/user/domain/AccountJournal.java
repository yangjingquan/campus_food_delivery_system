package com.campusfood.user.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** account_journal 表实体映射。 */
@TableName("account_journal")
public class AccountJournal {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String accountId;
    private String eventType;
    private String referenceId;
    private Long availableDelta;
    private Long frozenDelta;
    private String debtId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAccountId() { return accountId; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getReferenceId() { return referenceId; }
    public void setReferenceId(String referenceId) { this.referenceId = referenceId; }
    public Long getAvailableDelta() { return availableDelta; }
    public void setAvailableDelta(Long availableDelta) { this.availableDelta = availableDelta; }
    public Long getFrozenDelta() { return frozenDelta; }
    public void setFrozenDelta(Long frozenDelta) { this.frozenDelta = frozenDelta; }
    public String getDebtId() { return debtId; }
    public void setDebtId(String debtId) { this.debtId = debtId; }
}
