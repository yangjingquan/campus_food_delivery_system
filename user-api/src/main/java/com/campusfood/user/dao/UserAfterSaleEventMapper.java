package com.campusfood.user.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusfood.user.entity.UserAfterSaleEvent;
import org.apache.ibatis.annotations.Mapper;

/** user_after_sale_event 表数据访问接口。 */
@Mapper
public interface UserAfterSaleEventMapper extends BaseMapper<UserAfterSaleEvent> {
}
