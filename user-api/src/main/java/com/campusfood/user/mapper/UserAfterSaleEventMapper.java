package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusfood.user.domain.UserAfterSaleEvent;
import org.apache.ibatis.annotations.Mapper;

/** user_after_sale_event 表数据访问接口。 */
@Mapper
public interface UserAfterSaleEventMapper extends BaseMapper<UserAfterSaleEvent> {
}
