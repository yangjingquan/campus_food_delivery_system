package com.campusfood.merchant.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.campusfood.merchant.domain.vo.FoodCategoryVo;
import java.util.List;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.ResultMapping;
import org.junit.jupiter.api.Test;

class FoodCategoryMapperTest {
    @Test
    void categoryQueryCanConstructRecordsFromAggregateRows() throws Exception {
        var config = new MybatisConfiguration();
        String resource = "mapper/merchant/FoodCategoryMapper.xml";
        try (var input = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(input, config, resource, config.getSqlFragments()).parse();
        }

        // XML 能正常加载时，构造参数类型仍可能在查询返回数据后才暴露错误。
        var result = config.getMappedStatement(FoodCategoryMapper.class.getName() + ".listWithProductCount")
                .getResultMaps().getFirst();
        var args = result.getConstructorResultMappings();
        assertEquals(List.of("id", "name", "product_count"), args.stream().map(ResultMapping::getColumn).toList());
        var types = args.stream().map(ResultMapping::getJavaType).toList();
        for (long count : new long[] {0, 8}) {
            var row = config.getObjectFactory().create(result.getType(), types, List.of(1L, "餐品", count));
            assertEquals(new FoodCategoryVo(1L, "餐品", count), row);
        }
    }
}
