package com.campusfood.rider.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.rider.domain.RiderReminderSubscription;
import org.apache.ibatis.annotations.Mapper;

/** rider_reminder_subscription 表状态更新接口。 */
@Mapper
public interface RiderReminderSubscriptionMapper extends BaseMapper<RiderReminderSubscription> {
    default int claim(String riderId, String templateId, long now, long cutoff) {
        return update(null, Wrappers.<RiderReminderSubscription>lambdaUpdate()
                .set(RiderReminderSubscription::getRemaining, 0)
                .set(RiderReminderSubscription::getLastBatchAt, now)
                .set(RiderReminderSubscription::getLastStatus, "SENDING")
                .set(RiderReminderSubscription::getLastErrorCode, null)
                .eq(RiderReminderSubscription::getRiderId, riderId)
                .eq(RiderReminderSubscription::getTemplateId, templateId)
                .eq(RiderReminderSubscription::getRemaining, 1)
                .le(RiderReminderSubscription::getLastBatchAt, cutoff));
    }

    default int recordSendResult(String riderId, long batchAt, String status, String errorCode) {
        return update(null, Wrappers.<RiderReminderSubscription>lambdaUpdate()
                .set(RiderReminderSubscription::getLastStatus, status)
                .set(RiderReminderSubscription::getLastErrorCode, errorCode)
                .eq(RiderReminderSubscription::getRiderId, riderId)
                .eq(RiderReminderSubscription::getLastBatchAt, batchAt));
    }
}
