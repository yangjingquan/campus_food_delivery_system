package com.campusfood.merchant.service;

import com.campusfood.merchant.domain.dto.PrinterCredentialsDto;
import java.util.Map;

/** 打印平台及商户设备凭据服务接口。 */
public interface IPrinterCredentialsService {
    Map<String, Object> status(String merchant);

    PrinterCredentialsDto load(String merchant);
}
