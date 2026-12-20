package com.campusfood.admin.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import com.campusfood.admin.mapper.BusinessMapper;
import com.campusfood.admin.mapper.ConfigurationLockMapper;
import com.campusfood.admin.mapper.OperationsConfigMapper;
import com.campusfood.admin.service.impl.BusinessServiceImpl;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.session.LocalCacheScope;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@EnabledIfEnvironmentVariable(named = "PRICING_IT_JDBC", matches = "jdbc:mysql://(?:127\\.0\\.0\\.1|localhost):[0-9]+/campus_pricing_it(?:\\?.*)?")
class AdditionalMerchantFeeMysqlTest {
    @Test
    void savesVersionedFeesAndRetainsZeroForOlderClients() throws Exception {
        var datasource = new DriverManagerDataSource(System.getenv("PRICING_IT_JDBC"),
            System.getenv("PRICING_IT_USER"), System.getenv("PRICING_IT_PASSWORD"));
        Flyway.configure().dataSource(datasource).load().migrate();
        var config = new MybatisConfiguration();
        config.setLocalCacheScope(LocalCacheScope.STATEMENT);
        config.setMapUnderscoreToCamelCase(true);
        config.addMappers("com.campusfood.admin.mapper");
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(datasource);
        factory.setConfiguration(config);
        factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/**/*Mapper.xml"));
        var session = new SqlSessionTemplate(factory.getObject());
        var service = new BusinessServiceImpl(session.getMapper(BusinessMapper.class), null, null, null, null,
            session.getMapper(ConfigurationLockMapper.class), session.getMapper(OperationsConfigMapper.class));

        new TransactionTemplate(new DataSourceTransactionManager(datasource)).executeWithoutResult(status -> {
            status.setRollbackOnly();
            var patch = new HashMap<String, Object>(Map.of(
                "regularBatch", 30, "peakBatch", 20, "acceptTimeout", 30, "reminderInterval", 15,
                "serviceStart", "10:30", "serviceEnd", "20:30", "peakPeriods", List.of(),
                "feeCents", 300, "foodRate", 10, "deliveryRate", 20));
            var current = (Map<?, ?>) service.workspace("config").get("config");
            assertEquals(100, current.get("additionalMerchantFeeCents"));
            patch.put("version", current.get("version"));
            for (Number invalid : List.of(-1, 0.5)) {
                patch.put("additionalMerchantFeeCents", invalid);
                assertEquals(400, assertThrows(ResponseStatusException.class,
                    () -> service.action("config.save", Map.of("patch", patch), "test")).getStatusCode().value());
            }
            for (int fee : List.of(125, 0)) {
                patch.put("additionalMerchantFeeCents", fee);
                service.action("config.save", Map.of("patch", patch), "test");
                current = (Map<?, ?>) service.workspace("config").get("config");
                assertEquals(fee, current.get("additionalMerchantFeeCents"));
                patch.put("version", current.get("version"));
            }
            patch.remove("additionalMerchantFeeCents");
            service.action("config.save", Map.of("patch", patch), "test");
            var result = service.workspace("config");
            assertEquals(0, ((Map<?, ?>) result.get("config")).get("additionalMerchantFeeCents"));
            var history = (List<?>) result.get("history");
            assertEquals(125, ((Map<?, ?>) history.get(1)).get("additionalMerchantFeeCents"));
        });
    }
}
