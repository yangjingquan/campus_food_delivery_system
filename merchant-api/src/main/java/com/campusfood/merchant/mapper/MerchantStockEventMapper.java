package com.campusfood.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusfood.merchant.domain.MerchantStockEvent;
import org.apache.ibatis.annotations.Mapper;

/** 商户商品库存变更日志数据访问接口。 */
@Mapper
public interface MerchantStockEventMapper extends BaseMapper<MerchantStockEvent> {
}
