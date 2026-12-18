package com.campusfood.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campusfood.merchant.domain.MerchantProduct;
import org.apache.ibatis.annotations.Mapper;

/** 商户商品单表数据访问接口。 */
@Mapper
public interface MerchantProductMapper extends BaseMapper<MerchantProduct> {
    default int updateAvailability(String merchantId, String id, boolean available) {
        return update(null, Wrappers.<MerchantProduct>lambdaUpdate()
                .set(MerchantProduct::getAvailable, available)
                .setSql("edit_version=edit_version+1")
                .eq(MerchantProduct::getMerchantId, merchantId)
                .eq(MerchantProduct::getId, id));
    }
}
