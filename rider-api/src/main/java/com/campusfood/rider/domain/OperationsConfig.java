package com.campusfood.rider.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** operations_config 表实体映射。 */
@TableName("operations_config")
public class OperationsConfig {
    @TableId
    private Long id;
    private String serviceStart;
    private String serviceEnd;
    private String peakStart;
    private String peakEnd;
    private Integer regularBatch;
    private Integer peakBatch;
    private Integer reminderInterval;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getServiceStart() { return serviceStart; }
    public void setServiceStart(String serviceStart) { this.serviceStart = serviceStart; }
    public String getServiceEnd() { return serviceEnd; }
    public void setServiceEnd(String serviceEnd) { this.serviceEnd = serviceEnd; }
    public String getPeakStart() { return peakStart; }
    public void setPeakStart(String peakStart) { this.peakStart = peakStart; }
    public String getPeakEnd() { return peakEnd; }
    public void setPeakEnd(String peakEnd) { this.peakEnd = peakEnd; }
    public Integer getRegularBatch() { return regularBatch; }
    public void setRegularBatch(Integer regularBatch) { this.regularBatch = regularBatch; }
    public Integer getPeakBatch() { return peakBatch; }
    public void setPeakBatch(Integer peakBatch) { this.peakBatch = peakBatch; }
    public Integer getReminderInterval() { return reminderInterval; }
    public void setReminderInterval(Integer reminderInterval) { this.reminderInterval = reminderInterval; }
}
