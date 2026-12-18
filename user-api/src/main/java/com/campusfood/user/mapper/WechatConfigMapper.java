package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.WechatConfig;
import org.apache.ibatis.annotations.Mapper;

/** wechat_config 表数据访问接口。 */
@Mapper
public interface WechatConfigMapper extends BaseMapper<WechatConfig> {
    default WechatConfig findLatestAppId() {
        return selectOne(Wrappers.<WechatConfig>lambdaQuery()
                .select(WechatConfig::getUserAppId)
                .orderByDesc(WechatConfig::getId)
                .last("LIMIT 1"));
    }

    default WechatConfig findLatestPaymentConfig() {
        return selectOne(Wrappers.<WechatConfig>lambdaQuery()
                .select(WechatConfig::getId, WechatConfig::getUserAppId, WechatConfig::getMerchantNo,
                        WechatConfig::getSerialNo, WechatConfig::getPublicKeyId, WechatConfig::getPaymentCallback,
                        WechatConfig::getApiV3SecretId, WechatConfig::getMerchantPrivateSecretId,
                        WechatConfig::getWechatPublicSecretId)
                .orderByDesc(WechatConfig::getId)
                .last("LIMIT 1"));
    }

    default WechatConfig findLatestTransferConfig() {
        return selectOne(Wrappers.<WechatConfig>lambdaQuery()
                .select(WechatConfig::getId, WechatConfig::getUserAppId, WechatConfig::getMerchantNo,
                        WechatConfig::getSerialNo, WechatConfig::getPublicKeyId,
                        WechatConfig::getMerchantPrivateSecretId, WechatConfig::getWechatPublicSecretId)
                .orderByDesc(WechatConfig::getId)
                .last("LIMIT 1"));
    }
}
