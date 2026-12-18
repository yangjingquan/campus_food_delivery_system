package com.campusfood.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusfood.merchant.domain.MerchantProfileRevision;
import org.apache.ibatis.annotations.Mapper;

/** 商户资料变更申请单表数据访问接口。 */
@Mapper
public interface MerchantProfileRevisionMapper extends BaseMapper<MerchantProfileRevision> {
}
