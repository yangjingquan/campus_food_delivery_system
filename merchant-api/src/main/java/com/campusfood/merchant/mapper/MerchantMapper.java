package com.campusfood.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.merchant.domain.Merchant;
import org.apache.ibatis.annotations.Mapper;

/** 商户表数据访问接口。 */
@Mapper
public interface MerchantMapper extends BaseMapper<Merchant> {
    default int resubmitRejected(String id, String name, String contact, String phone, String address) {
        return update(null, Wrappers.<Merchant>lambdaUpdate()
                .set(Merchant::getName, name)
                .set(Merchant::getContact, contact)
                .set(Merchant::getPhone, phone)
                .set(Merchant::getAddress, address)
                .set(Merchant::getAuditStatus, "PENDING_REVIEW")
                .set(Merchant::getAuditReason, null)
                .eq(Merchant::getId, id));
    }

    default int updateBusinessStatus(String id, String businessStatus) {
        return update(null, Wrappers.<Merchant>lambdaUpdate()
                .set(Merchant::getBusinessStatus, businessStatus)
                .eq(Merchant::getId, id)
                .eq(Merchant::getAuditStatus, "APPROVED")
                .isNull(Merchant::getDeletedAt));
    }

    default int updateMinimumOrderCents(String id, long cents) {
        return update(null, Wrappers.<Merchant>lambdaUpdate()
                .set(Merchant::getMinimumOrderCents, cents)
                .eq(Merchant::getId, id)
                .eq(Merchant::getAuditStatus, "APPROVED")
                .isNull(Merchant::getDeletedAt));
    }
}
