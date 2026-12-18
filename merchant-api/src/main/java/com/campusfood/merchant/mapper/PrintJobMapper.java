package com.campusfood.merchant.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 打印任务复杂联表与锁行数据访问接口。 */
@Mapper
public interface PrintJobMapper {
    List<Map<String, Object>> lockOwnedOrder(@Param("orderId") String orderId, @Param("merchantId") String merchantId);

    List<Map<String, Object>> findJobByRequestKey(@Param("merchantId") String merchantId,
            @Param("requestKey") String requestKey);

    List<Map<String, Object>> findActiveJobs(@Param("merchantId") String merchantId, @Param("orderId") String orderId);

    List<Map<String, Object>> findLatestJob(@Param("merchantId") String merchantId, @Param("orderId") String orderId);

    int insertJobIfAbsent(@Param("id") String id, @Param("merchantId") String merchantId,
            @Param("orderId") String orderId, @Param("requestKey") String requestKey,
            @Param("createdAt") long createdAt, @Param("updatedAt") long updatedAt);

    int failUnacceptedOrClosedWaitingJobs(@Param("now") long now, @Param("cutoff") long cutoff);

    List<Map<String, Object>> listWaitingReadyJobs();
}
