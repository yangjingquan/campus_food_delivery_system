package com.campusfood.user.service;

import com.campusfood.user.domain.dto.PaymentCredentials;
import com.campusfood.user.domain.dto.TransferConfiguration;
import com.campusfood.user.domain.dto.WechatCredentials;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 微信小程序与支付配置读取服务接口。 */
public interface IWechatConfigurationService {
    String currentAppId();

    WechatCredentials credentials();

    Long currentPaymentVersion();

    PaymentCredentials payment(long version);

    TransferConfiguration currentTransferConfiguration();

    PaymentCredentials transferPayment(long version, boolean merchant, String appId);

    static ResponseStatusException paymentUnavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "微信支付暂不可用，请稍后重试");
    }
}
