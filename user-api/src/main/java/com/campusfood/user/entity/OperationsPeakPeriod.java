package com.campusfood.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** operations_peak_period 表条件构造器字段映射。 */
@TableName("operations_peak_period")
public class OperationsPeakPeriod {
    private Long configId;
    private String startTime;
    private String endTime;

    public Long getConfigId() { return configId; }
    public void setConfigId(Long configId) { this.configId = configId; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
}
