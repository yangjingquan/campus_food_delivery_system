package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.Merchant;
import org.apache.ibatis.annotations.Mapper;

/** merchant 表条件查询接口。 */
@Mapper
public interface MerchantMapper extends BaseMapper<Merchant> {
    default boolean existsApproved(String merchantId) {
        Long count = selectCount(Wrappers.<Merchant>lambdaQuery()
                .eq(Merchant::getId, merchantId)
                .eq(Merchant::getAuditStatus, "APPROVED"));
        return count != null && count > 0;
    }
}
