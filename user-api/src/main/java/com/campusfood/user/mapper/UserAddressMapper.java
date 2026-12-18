package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.UserAddress;
import java.math.BigDecimal;
import org.apache.ibatis.annotations.Mapper;

/** 用户收餐地址单表数据访问接口。 */
@Mapper
public interface UserAddressMapper extends BaseMapper<UserAddress> {
    default long countByUserId(long userId) {
        Long count = selectCount(Wrappers.<UserAddress>lambdaQuery().eq(UserAddress::getUserId, userId));
        return count == null ? 0L : count;
    }

    default int clearDefaultByUserId(long userId) {
        return update(null, Wrappers.<UserAddress>lambdaUpdate()
                .set(UserAddress::getIsDefault, false)
                .eq(UserAddress::getUserId, userId));
    }

    default int updateOwned(String id, long userId, String receiverName, String phone, String building,
                            String room, BigDecimal latitude, BigDecimal longitude, boolean isDefault) {
        return update(null, Wrappers.<UserAddress>lambdaUpdate()
                .set(UserAddress::getReceiverName, receiverName)
                .set(UserAddress::getPhone, phone)
                .set(UserAddress::getBuilding, building)
                .set(UserAddress::getRoom, room)
                .set(UserAddress::getLatitude, latitude)
                .set(UserAddress::getLongitude, longitude)
                .set(UserAddress::getIsDefault, isDefault)
                .eq(UserAddress::getId, id)
                .eq(UserAddress::getUserId, userId));
    }

    default int deleteOwned(String id, long userId) {
        return delete(Wrappers.<UserAddress>lambdaQuery()
                .eq(UserAddress::getId, id)
                .eq(UserAddress::getUserId, userId));
    }
}
