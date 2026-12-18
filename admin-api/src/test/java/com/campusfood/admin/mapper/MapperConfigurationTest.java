package com.campusfood.admin.mapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.spring.MybatisSqlSessionFactoryBean;
import javax.sql.DataSource;
import org.apache.ibatis.session.LocalCacheScope;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.type.JdbcType;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/** 校验全部 MyBatis-Plus 实体映射、Mapper 接口与 XML 语句均能正确解析绑定。 */
class MapperConfigurationTest {
    @Test
    void loadsAllMappersAndXmlStatementsWithoutErrors() throws Exception {
        var config = new MybatisConfiguration();
        config.setCallSettersOnNulls(true);
        config.setJdbcTypeForNull(JdbcType.NULL);
        config.setLocalCacheScope(LocalCacheScope.STATEMENT);
        config.setMapUnderscoreToCamelCase(true);
        config.addMappers("com.campusfood.admin.mapper");

        var factoryBean = new MybatisSqlSessionFactoryBean();
        factoryBean.setDataSource(mock(DataSource.class));
        factoryBean.setConfiguration(config);
        factoryBean.setMapperLocations(
                new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/**/*Mapper.xml"));

        SqlSessionFactory factory = factoryBean.getObject();
        assertNotNull(factory);
        var loaded = factory.getConfiguration();
        assertFalse(loaded.getMappedStatementNames().isEmpty());
        for (String statement : new String[] {
            "com.campusfood.admin.mapper.AdminMapper.listMerchants",
            "com.campusfood.admin.mapper.AdminMapper.hasBindingColumn",
            "com.campusfood.admin.mapper.AuthorizationMapper.findPermissions",
            "com.campusfood.admin.mapper.AuthorizationMapper.listRoles",
            "com.campusfood.admin.mapper.BusinessMapper.listWithdrawals",
            "com.campusfood.admin.mapper.BusinessMapper.insertOperationsConfig",
            "com.campusfood.admin.mapper.HomeBannerMapper.selectList",
            "com.campusfood.admin.mapper.MerchantMapper.lockEnrollmentRequest",
            "com.campusfood.admin.mapper.MerchantMapper.lockMemberActiveWithdrawal",
            "com.campusfood.admin.mapper.MerchantPricingRuleMapper.listSettlementSnapshots",
            "com.campusfood.admin.mapper.MiniProgramAccountMapper.upsertMerchantIdentity",
            "com.campusfood.admin.mapper.MiniProgramAccountMapper.lockMerchantIdentityProfile",
            "com.campusfood.admin.mapper.MiniProgramAccountMapper.lockRiderIdentityProfile",
            "com.campusfood.admin.mapper.PrintingSettingsMapper.lockCurrent",
            "com.campusfood.admin.mapper.RiderMapper.lockDeliveringOrder",
            "com.campusfood.admin.mapper.RiderMapper.resetAuditIfNoStudentCard",
            "com.campusfood.admin.mapper.UserDirectoryMapper.list",
            "com.campusfood.admin.mapper.WechatMapper.listVersions",
            "com.campusfood.admin.mapper.WithdrawalMapper.lockMerchantRecipient",
            "com.campusfood.admin.mapper.WithdrawalMapper.lockMerchantRetryRecipient"
        }) {
            assertNotNull(loaded.getMappedStatement(statement), "Missing statement: " + statement);
        }
    }
}
