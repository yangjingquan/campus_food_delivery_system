package com.campusfood.rider.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** rider_reminder_subscription 表实体映射。 */
@TableName("rider_reminder_subscription")
public class RiderReminderSubscription {
    @TableId(type = IdType.INPUT)
    private String riderId;
    private String templateId;
    private Integer remaining;
    private Long lastBatchAt;
    private String lastStatus;
    private String lastErrorCode;

    public String getRiderId() { return riderId; }
    public void setRiderId(String riderId) { this.riderId = riderId; }
    public String getTemplateId() { return templateId; }
    public void setTemplateId(String templateId) { this.templateId = templateId; }
    public Integer getRemaining() { return remaining; }
    public void setRemaining(Integer remaining) { this.remaining = remaining; }
    public Long getLastBatchAt() { return lastBatchAt; }
    public void setLastBatchAt(Long lastBatchAt) { this.lastBatchAt = lastBatchAt; }
    public String getLastStatus() { return lastStatus; }
    public void setLastStatus(String lastStatus) { this.lastStatus = lastStatus; }
    public String getLastErrorCode() { return lastErrorCode; }
    public void setLastErrorCode(String lastErrorCode) { this.lastErrorCode = lastErrorCode; }
}
