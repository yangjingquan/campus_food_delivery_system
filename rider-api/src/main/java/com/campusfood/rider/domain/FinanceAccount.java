package com.campusfood.rider.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** finance_account 表实体映射。 */
@TableName("finance_account")
public class FinanceAccount {
    @TableId(type = IdType.INPUT)
    private String id;
    private String name;
    private String type;
    private String status;
    private Long balanceCents;
    private Long frozenCents;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getBalanceCents() { return balanceCents; }
    public void setBalanceCents(Long balanceCents) { this.balanceCents = balanceCents; }
    public Long getFrozenCents() { return frozenCents; }
    public void setFrozenCents(Long frozenCents) { this.frozenCents = frozenCents; }
}
