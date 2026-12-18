package com.campusfood.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.admin.domain.OperationsConfig;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

/** 运营配置版本的条件查询。 */
@Mapper
public interface OperationsConfigMapper extends BaseMapper<OperationsConfig> {
    default Long lockLatestVersion() {
        List<Object> rows = selectObjs(Wrappers.<OperationsConfig>lambdaQuery()
                .select(OperationsConfig::getId).orderByDesc(OperationsConfig::getId).last("LIMIT 1 FOR UPDATE"));
        return rows.isEmpty() ? null : ((Number) rows.get(0)).longValue();
    }
}
