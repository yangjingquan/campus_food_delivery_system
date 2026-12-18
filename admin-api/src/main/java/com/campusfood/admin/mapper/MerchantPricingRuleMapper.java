package com.campusfood.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusfood.admin.domain.MerchantPricingRule;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商户计费规则与订单结算快照数据访问接口。 */
@Mapper
public interface MerchantPricingRuleMapper extends BaseMapper<MerchantPricingRule> {
    List<Map<String, Object>> listSettlementSnapshots(@Param("orderId") String orderId);
}
