package com.campusfood.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.admin.domain.Rider;
import com.campusfood.domain.BusinessStates.Audit;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 骑手审核、身份绑定及待办统计。 */
@Mapper
public interface RiderMapper extends BaseMapper<Rider> {
    default int updatePendingAudit(Audit status, String reason, String id) {
        return update(null, Wrappers.<Rider>lambdaUpdate()
                .set(Rider::getAuditStatus, status).set(Rider::getAuditReason, reason)
                .eq(Rider::getId, id).eq(Rider::getAuditStatus, Audit.PENDING_REVIEW));
    }

    default Integer countPending() {
        return Math.toIntExact(selectCount(Wrappers.<Rider>lambdaQuery().eq(Rider::getAuditStatus, Audit.PENDING_REVIEW)));
    }

    String lockIdentity(@Param("id") String id);

    int createFinanceAccount(@Param("id") String id, @Param("name") String name);

    Map<String, Object> studentCard(@Param("id") String id);

    int resetAuditIfNoStudentCard(@Param("id") String id);

    List<String> lockDeliveringOrder(@Param("riderId") String riderId);

    int unbindIdentity(@Param("identityId") String identityId);

    int deleteRiderSessions(@Param("identityId") String identityId);

    int deleteRiderReminderSubscriptions(@Param("identityId") String identityId);

    default int resetAuditStatus(String id) {
        return update(null, Wrappers.<Rider>lambdaUpdate()
                .set(Rider::getAuditStatus, Audit.NOT_ENROLLED)
                .set(Rider::getAuditReason, null)
                .eq(Rider::getId, id));
    }
}
