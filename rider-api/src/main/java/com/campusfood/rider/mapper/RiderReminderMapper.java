package com.campusfood.rider.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 骑手配送提醒关联查询与订阅写入接口。 */
@Mapper
public interface RiderReminderMapper {
    int upsertSubscription(@Param("templateId") String templateId, @Param("riderId") String riderId);

    Map<String, Object> findWaitingSummary(@Param("now") long now);

    List<Map<String, Object>> listEligibleRecipients(@Param("appId") String appId,
                                                     @Param("templateId") String templateId,
                                                     @Param("cutoff") long cutoff);
}
