package com.campusfood.rider.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.rider.domain.OperationsConfig;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** operations_config 表数据访问接口。 */
@Mapper
public interface OperationsConfigMapper extends BaseMapper<OperationsConfig> {
    default Integer findLatestReminderInterval() {
        List<Object> values = selectObjs(Wrappers.<OperationsConfig>lambdaQuery()
                .select(OperationsConfig::getReminderInterval)
                .orderByDesc(OperationsConfig::getId)
                .last("LIMIT 1"));
        return values.isEmpty() || values.get(0) == null ? null : ((Number) values.get(0)).intValue();
    }
}
