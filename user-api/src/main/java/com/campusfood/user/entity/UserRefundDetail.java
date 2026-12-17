package com.campusfood.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

/** user_refund_detail 表实体映射。 */
@TableName("user_refund_detail")
public class UserRefundDetail {
    @TableId
    private String refundId;
    private String description;
    private Boolean restoreStock;
    private String originalOnlineFailure;
    private Long waitUntil;
    private Long wechatNextAt;
    private Boolean wechatAttempted;

    public String getRefundId() { return refundId; }
    public void setRefundId(String refundId) { this.refundId = refundId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Boolean getRestoreStock() { return restoreStock; }
    public void setRestoreStock(Boolean restoreStock) { this.restoreStock = restoreStock; }
    public String getOriginalOnlineFailure() { return originalOnlineFailure; }
    public void setOriginalOnlineFailure(String originalOnlineFailure) { this.originalOnlineFailure = originalOnlineFailure; }
    public Long getWaitUntil() { return waitUntil; }
    public void setWaitUntil(Long waitUntil) { this.waitUntil = waitUntil; }
    public Long getWechatNextAt() { return wechatNextAt; }
    public void setWechatNextAt(Long wechatNextAt) { this.wechatNextAt = wechatNextAt; }
    public Boolean getWechatAttempted() { return wechatAttempted; }
    public void setWechatAttempted(Boolean wechatAttempted) { this.wechatAttempted = wechatAttempted; }
}
