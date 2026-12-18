package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campusfood.user.domain.OrderNote;
import org.apache.ibatis.annotations.Mapper;

/** order_note 表数据访问接口。 */
@Mapper
public interface OrderNoteMapper extends BaseMapper<OrderNote> {
}
