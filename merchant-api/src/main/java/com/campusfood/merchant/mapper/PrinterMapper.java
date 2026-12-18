package com.campusfood.merchant.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 商鹏云平台与商户设备加密凭据查询接口。 */
@Mapper
public interface PrinterMapper {
    List<Map<String, Object>> findPrinterStatus(@Param("merchantId") String merchantId);

    List<Map<String, Object>> findPrinterCredentials(@Param("merchantId") String merchantId);
}
