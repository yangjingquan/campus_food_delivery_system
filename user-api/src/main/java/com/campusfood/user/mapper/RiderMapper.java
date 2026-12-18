package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.Rider;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** rider 表数据访问接口。 */
@Mapper
public interface RiderMapper extends BaseMapper<Rider> {
    default List<String> lockApprovedEnabledName(String riderId) {
        return selectObjs(Wrappers.<Rider>lambdaQuery()
                .select(Rider::getName)
                .eq(Rider::getId, riderId)
                .eq(Rider::getAuditStatus, "APPROVED")
                .eq(Rider::getEnabled, true)
                .last("FOR UPDATE"))
                .stream().map(Object::toString).toList();
    }

    default int incrementDeliveries(String riderId) {
        return update(null, Wrappers.<Rider>lambdaUpdate()
                .setIncrBy(Rider::getDeliveries, 1)
                .eq(Rider::getId, riderId));
    }
}
