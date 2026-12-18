package com.campusfood.rider.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/** MyBatis-Plus 与 Mapper 扫描配置。 */
@Configuration
@MapperScan("com.campusfood.rider.mapper")
public class MybatisPlusConfig {
}
