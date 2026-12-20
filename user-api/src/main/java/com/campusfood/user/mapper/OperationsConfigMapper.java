package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.OperationsConfig;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

/** operations_config 表数据访问接口。 */
@Mapper
public interface OperationsConfigMapper extends BaseMapper<OperationsConfig> {
    default OperationsConfig findLatest() {
        return selectOne(Wrappers.<OperationsConfig>lambdaQuery()
                .select(OperationsConfig::getId, OperationsConfig::getFeeCents, OperationsConfig::getFeeBps,
                        OperationsConfig::getAdditionalMerchantFeeCents,
                        OperationsConfig::getRegularBatch, OperationsConfig::getPeakBatch,
                        OperationsConfig::getServiceStart, OperationsConfig::getServiceEnd,
                        OperationsConfig::getPeakStart, OperationsConfig::getPeakEnd,
                        OperationsConfig::getAcceptTimeout, OperationsConfig::getReminderInterval)
                .orderByDesc(OperationsConfig::getId)
                .last("LIMIT 1"));
    }

    default Integer findLatestAcceptTimeout() {
        List<Object> values = selectObjs(Wrappers.<OperationsConfig>lambdaQuery()
                .select(OperationsConfig::getAcceptTimeout)
                .orderByDesc(OperationsConfig::getId)
                .last("LIMIT 1"));
        return values.isEmpty() || values.get(0) == null ? null : ((Number) values.get(0)).intValue();
    }

    default Map<String, Object> findLatestBatchRule() {
        List<Map<String, Object>> rows = selectMaps(Wrappers.<OperationsConfig>lambdaQuery()
                .select(OperationsConfig::getId, OperationsConfig::getServiceStart, OperationsConfig::getServiceEnd,
                        OperationsConfig::getPeakStart, OperationsConfig::getPeakEnd,
                        OperationsConfig::getRegularBatch, OperationsConfig::getPeakBatch)
                .orderByDesc(OperationsConfig::getId)
                .last("LIMIT 1"));
        return rows.isEmpty() ? null : rows.get(0);
    }
}
