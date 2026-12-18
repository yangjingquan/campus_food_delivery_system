package com.campusfood.merchant.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商户店铺档案、入驻申请与图片数据访问接口。 */
@Mapper
public interface StoreMapper {
    Map<String, Object> findStoreProfile(@Param("merchantId") String merchantId);

    List<Map<String, Object>> findProfileRevision(@Param("merchantId") String merchantId);

    List<Map<String, Object>> findActiveEnrollment(@Param("identityId") long identityId);

    Map<String, Object> lockIdentityMerchantId(@Param("identityId") long identityId);

    List<String> lockEnrollmentStatuses(@Param("identityId") long identityId);

    int upsertEnrollmentWithPhoto(@Param("identityId") long identityId, @Param("name") String name,
            @Param("contact") String contact, @Param("phone") String phone, @Param("address") String address,
            @Param("imageData") byte[] imageData, @Param("mediaType") String mediaType);

    int updateEnrollmentWithoutPhoto(@Param("identityId") long identityId, @Param("name") String name,
            @Param("contact") String contact, @Param("phone") String phone, @Param("address") String address);

    List<String> lockMerchantAuditStatus(@Param("merchantId") String merchantId);

    int upsertStorePhoto(@Param("merchantId") String merchantId, @Param("imageData") byte[] imageData,
            @Param("mediaType") String mediaType);

    List<String> findRevisionStatus(@Param("merchantId") String merchantId);

    int insertProfileRevision(@Param("merchantId") String merchantId, @Param("name") String name,
            @Param("contact") String contact, @Param("phone") String phone, @Param("address") String address,
            @Param("imageData") byte[] imageData, @Param("mediaType") String mediaType);

    List<Map<String, Object>> findEnrollmentPhoto(@Param("identityId") long identityId);

    List<Map<String, Object>> findStorePhoto(@Param("merchantId") String merchantId);
}
