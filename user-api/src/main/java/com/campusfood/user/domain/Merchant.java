package com.campusfood.user.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** merchant 表条件构造器字段映射。 */
@TableName("merchant")
public class Merchant {
    @TableId
    private String id;
    private String auditStatus;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAuditStatus() { return auditStatus; }
    public void setAuditStatus(String auditStatus) { this.auditStatus = auditStatus; }
}
