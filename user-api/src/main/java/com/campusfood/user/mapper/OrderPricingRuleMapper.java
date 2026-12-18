package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusfood.user.domain.OrderPricingRule;
import org.apache.ibatis.annotations.Mapper;

/** order_pricing_rule 表数据访问接口。 */
@Mapper
public interface OrderPricingRuleMapper extends BaseMapper<OrderPricingRule> {
}
