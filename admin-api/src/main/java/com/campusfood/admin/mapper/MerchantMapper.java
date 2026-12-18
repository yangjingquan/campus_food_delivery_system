package com.campusfood.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.admin.domain.Merchant;
import com.campusfood.domain.BusinessStates.Audit;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商户档案、审核、入驻申请及门店图片数据访问接口。 */
@Mapper
public interface MerchantMapper extends BaseMapper<Merchant> {
    default int updatePendingAudit(Audit status, String reason, String id) {
        return update(null, Wrappers.<Merchant>lambdaUpdate()
                .set(Merchant::getAuditStatus, status).set(Merchant::getAuditReason, reason)
                .isNull(Merchant::getDeletedAt)
                .eq(Merchant::getId, id).eq(Merchant::getAuditStatus, Audit.PENDING_REVIEW));
    }

    String lockStore(@Param("id") String id);

    String lockPendingRevision(@Param("id") String id);

    void createFinanceAccount(@Param("id") String id, @Param("name") String name);

    int reviewRevision(@Param("id") String id, @Param("status") Audit status, @Param("reason") String reason);

    void applyRevision(@Param("id") String id);

    void applyPhotoRevision(@Param("id") String id);

    void savePhoto(@Param("id") String id, @Param("data") byte[] data, @Param("mediaType") String mediaType);

    Map<String, Object> currentPhoto(@Param("id") String id);

    Map<String, Object> revisionPhoto(@Param("id") String id);

    Integer countPendingRevisions();

    int countPendingApplications();

    default Integer countPending() {
        return Math.toIntExact(selectCount(Wrappers.<Merchant>lambdaQuery().eq(Merchant::getAuditStatus, Audit.PENDING_REVIEW)
                .isNull(Merchant::getDeletedAt)))
                + countPendingRevisions() + countPendingApplications();
    }

    List<Long> lockBoundIdentityIds(@Param("merchantId") String merchantId);

    boolean hasPendingEnrollmentRequest(@Param("name") String name, @Param("address") String address);

    List<String> lockExistingStoreByNameAndAddress(@Param("name") String name, @Param("address") String address);

    List<String> lockEnrollmentRequestStatus(@Param("identityId") long identityId);

    List<Map<String, Object>> lockBoundMember(@Param("identityId") long identityId, @Param("merchantId") String merchantId);

    List<String> lockMemberActiveWithdrawal(@Param("merchantId") String merchantId, @Param("identityId") long identityId,
                                            @Param("appId") Object appId, @Param("openId") Object openId);

    boolean hasOtherBoundMember(@Param("merchantId") String merchantId, @Param("identityId") long identityId);

    int unbindIdentity(@Param("identityId") long identityId);

    int deleteMerchantSessions(@Param("identityId") long identityId);

    List<Map<String, Object>> lockEnrollmentRequest(@Param("identityId") long identityId);

    int copyEnrollmentPhotoToStore(@Param("merchantId") String merchantId, @Param("identityId") long identityId);

    List<String> lockStoreAuditStatus(@Param("id") String id);

    int updateEnrollmentRequest(@Param("status") String status, @Param("reason") String reason,
                                @Param("merchantId") String merchantId, @Param("identityId") long identityId);

    List<Map<String, Object>> findPendingApplicationPhoto(@Param("applicationId") String applicationId);
}
