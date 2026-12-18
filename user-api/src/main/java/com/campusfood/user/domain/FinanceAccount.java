package com.campusfood.user.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** finance_account 表条件构造器字段映射。 */
@TableName("finance_account")
public class FinanceAccount {
    @TableId
    private String id;
    private String type;
    private Long balanceCents;
    private String status;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Long getBalanceCents() { return balanceCents; }
    public void setBalanceCents(Long balanceCents) { this.balanceCents = balanceCents; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
