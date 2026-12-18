package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.UserRefundDetail;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

/** user_refund_detail 表数据访问接口。 */
@Mapper
public interface UserRefundDetailMapper extends BaseMapper<UserRefundDetail> {
    default boolean existsWechatInChannel(String refundId) {
        Long count = selectCount(Wrappers.<UserRefundDetail>lambdaQuery()
                .eq(UserRefundDetail::getRefundId, refundId)
                .isNotNull(UserRefundDetail::getWechatNextAt));
        return count != null && count > 0;
    }

    default int setOriginalOnlineFailure(String refundId, String failure) {
        return update(null, Wrappers.<UserRefundDetail>lambdaUpdate()
                .set(UserRefundDetail::getOriginalOnlineFailure, failure)
                .eq(UserRefundDetail::getRefundId, refundId));
    }

    default int setWaitUntil(String refundId, long waitUntil) {
        return update(null, Wrappers.<UserRefundDetail>lambdaUpdate()
                .set(UserRefundDetail::getWaitUntil, waitUntil)
                .eq(UserRefundDetail::getRefundId, refundId));
    }

    default int setWechatNextAt(String refundId, long nextAt) {
        return update(null, Wrappers.<UserRefundDetail>lambdaUpdate()
                .set(UserRefundDetail::getWechatNextAt, nextAt)
                .eq(UserRefundDetail::getRefundId, refundId));
    }

    default List<Map<String, Object>> lockWechatState(String refundId) {
        return selectMaps(Wrappers.<UserRefundDetail>lambdaQuery()
                .select(UserRefundDetail::getWechatNextAt, UserRefundDetail::getWechatAttempted)
                .eq(UserRefundDetail::getRefundId, refundId)
                .last("FOR UPDATE"));
    }

    default int updateWechatAttempt(String refundId, long nextAt, boolean attempted) {
        return update(null, Wrappers.<UserRefundDetail>lambdaUpdate()
                .set(UserRefundDetail::getWechatNextAt, nextAt)
                .set(UserRefundDetail::getWechatAttempted, attempted)
                .eq(UserRefundDetail::getRefundId, refundId));
    }
}
