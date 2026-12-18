package com.campusfood.rider.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 骑手收益汇总、提现记录与微信收款确认关联查询接口。 */
@Mapper
public interface RiderFinanceMapper {
    Map<String, Object> findOrderTotals(@Param("todayStart") long todayStart, @Param("rider") String rider);

    List<Map<String, Object>> findRiderAccountBalance(@Param("rider") String rider);

    Long sumPaidOutCents(@Param("rider") String rider);

    Long countPendingReceipt(@Param("rider") String rider);

    List<Map<String, Object>> listWithdrawals(@Param("rider") String rider, @Param("offset") int offset);

    List<Map<String, Object>> findWithdrawal(@Param("rider") String rider, @Param("id") String id);

    List<Map<String, Object>> listWithdrawalTimeline(@Param("id") String id);

    List<Map<String, Object>> findConfirmationParameters(@Param("id") String id,
                                                         @Param("rider") String rider,
                                                         @Param("minCheckedAt") long minCheckedAt);
}
