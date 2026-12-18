package com.campusfood.merchant.service;

import com.campusfood.merchant.domain.dto.PrinterCredentialsDto;

/** 商鹏云打印客户端接口。 */
public interface ISpyunClient {
    void bind(PrinterCredentialsDto credentials);

    String print(PrinterCredentialsDto credentials, String content);
}
