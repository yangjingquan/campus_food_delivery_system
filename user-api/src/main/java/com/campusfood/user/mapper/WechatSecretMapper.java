package com.campusfood.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.user.domain.WechatSecret;
import org.apache.ibatis.annotations.Mapper;

/** wechat_secret 表数据访问接口。 */
@Mapper
public interface WechatSecretMapper extends BaseMapper<WechatSecret> {
    default WechatSecret findSecretById(Long id) {
        if (id == null) return null;
        return selectOne(Wrappers.<WechatSecret>lambdaQuery()
                .select(WechatSecret::getPurpose, WechatSecret::getNonce,
                        WechatSecret::getCiphertext, WechatSecret::getKeyFingerprint)
                .eq(WechatSecret::getId, id));
    }
}
