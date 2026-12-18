package com.campusfood.rider.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.rider.domain.Rider;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** rider 表数据访问接口。 */
@Mapper
public interface RiderMapper extends BaseMapper<Rider> {
    default boolean existsById(String id) {
        Long count = selectCount(Wrappers.<Rider>lambdaQuery().eq(Rider::getId, id));
        return count != null && count > 0;
    }

    default List<String> lockAuditStatuses(String id) {
        return selectObjs(Wrappers.<Rider>lambdaQuery()
                .select(Rider::getAuditStatus)
                .eq(Rider::getId, id)
                .last("FOR UPDATE"))
                .stream()
                .map(value -> value == null ? null : value.toString())
                .toList();
    }

    default int resubmitApplication(String id, String name, String phone, String gender,
                                    String availability, String availableTime) {
        return update(null, Wrappers.<Rider>lambdaUpdate()
                .set(Rider::getName, name)
                .set(Rider::getPhone, phone)
                .set(Rider::getGender, gender)
                .set(Rider::getAvailability, availability)
                .set(Rider::getAvailableTime, availableTime)
                .set(Rider::getAuditStatus, "PENDING_REVIEW")
                .set(Rider::getAuditReason, null)
                .eq(Rider::getId, id));
    }
}
