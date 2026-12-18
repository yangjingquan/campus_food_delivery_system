package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.UserOrderItem;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** user_order_item 表数据访问接口。 */
@Mapper
public interface UserOrderItemMapper extends BaseMapper<UserOrderItem> {
    default List<UserOrderItem> detailLines(String orderId) {
        return selectList(Wrappers.<UserOrderItem>lambdaQuery()
                .eq(UserOrderItem::getOrderId, orderId).orderByAsc(UserOrderItem::getId));
    }

    default List<UserOrderItem> listProductQuantities(String orderId) {
        return selectList(Wrappers.<UserOrderItem>lambdaQuery()
                .select(UserOrderItem::getProductId, UserOrderItem::getQuantity)
                .eq(UserOrderItem::getOrderId, orderId));
    }
}
