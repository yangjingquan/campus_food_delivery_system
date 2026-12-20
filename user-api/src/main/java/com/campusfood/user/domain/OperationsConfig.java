package com.campusfood.user.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** operations_config 表条件构造器字段映射。 */
@TableName("operations_config")
public class OperationsConfig {
    @TableId
    private Long id;
    private Integer additionalMerchantFeeCents;
    private Long feeCents;
    private Integer feeBps;
    private Integer regularBatch;
    private Integer peakBatch;
    private String serviceStart;
    private String serviceEnd;
    private String peakStart;
    private String peakEnd;
    private Integer acceptTimeout;
    private Integer reminderInterval;

    public Integer getAdditionalMerchantFeeCents() { return additionalMerchantFeeCents; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getFeeCents() { return feeCents; }
    public void setFeeCents(Long feeCents) { this.feeCents = feeCents; }
    public Integer getFeeBps() { return feeBps; }
    public void setFeeBps(Integer feeBps) { this.feeBps = feeBps; }
    public Integer getRegularBatch() { return regularBatch; }
    public void setRegularBatch(Integer regularBatch) { this.regularBatch = regularBatch; }
    public Integer getPeakBatch() { return peakBatch; }
    public void setPeakBatch(Integer peakBatch) { this.peakBatch = peakBatch; }
    public String getServiceStart() { return serviceStart; }
    public void setServiceStart(String serviceStart) { this.serviceStart = serviceStart; }
    public String getServiceEnd() { return serviceEnd; }
    public void setServiceEnd(String serviceEnd) { this.serviceEnd = serviceEnd; }
    public String getPeakStart() { return peakStart; }
    public void setPeakStart(String peakStart) { this.peakStart = peakStart; }
    public String getPeakEnd() { return peakEnd; }
    public void setPeakEnd(String peakEnd) { this.peakEnd = peakEnd; }
    public Integer getAcceptTimeout() { return acceptTimeout; }
    public void setAcceptTimeout(Integer acceptTimeout) { this.acceptTimeout = acceptTimeout; }
    public Integer getReminderInterval() { return reminderInterval; }
    public void setReminderInterval(Integer reminderInterval) { this.reminderInterval = reminderInterval; }
}
