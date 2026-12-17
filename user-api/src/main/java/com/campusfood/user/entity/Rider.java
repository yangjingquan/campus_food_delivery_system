package com.campusfood.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** rider 表条件构造器字段映射。 */
@TableName("rider")
public class Rider {
    @TableId
    private String id;
    private String name;
    private String auditStatus;
    private Boolean enabled;
    private Integer deliveries;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAuditStatus() { return auditStatus; }
    public void setAuditStatus(String auditStatus) { this.auditStatus = auditStatus; }
    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }
    public Integer getDeliveries() { return deliveries; }
    public void setDeliveries(Integer deliveries) { this.deliveries = deliveries; }
}
