package com.campusfood.admin.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/** MyBatis-Plus 与 Mapper 扫描配置。 */
@Configuration
@MapperScan("com.campusfood.admin.mapper")
public class MybatisPlusConfig {
}
