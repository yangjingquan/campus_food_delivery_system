package com.campusfood.admin.controller;

import com.campusfood.admin.common.utils.ServletAuthUtils;
import com.campusfood.admin.service.IWithdrawalService;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 提供受内部密钥保护的提现及渠道结果接口。 */
@RestController
@RequestMapping("/internal/v1")
public class InternalWithdrawalController {
    private final IWithdrawalService withdrawals;
    @Value("${app.internal-api-key:}")
    private String internalApiKey;

    public InternalWithdrawalController(IWithdrawalService withdrawals) {
        this.withdrawals = withdrawals;
    }

    /** 内部密钥未配置时关闭接口；使用固定时间比较校验调用方。 */
    private void authorize(String key) {
        ServletAuthUtils.verifyInternalKey(internalApiKey, key);
    }

    @PostMapping("/withdrawals")
    public Map<String, Object> request(@RequestHeader(value = "X-Internal-Key", required = false) String key,
                                       @RequestBody Map<String, Object> body) {
        authorize(key);
        return withdrawals.request(body);
    }

    @PostMapping("/withdrawals/{id}/transfer/prepare")
    public Map<String, Object> prepare(@RequestHeader(value = "X-Internal-Key", required = false) String key,
                                       @PathVariable String id) {
        authorize(key);
        return withdrawals.prepareTransfer(id);
    }

    // 此接口接收可信内部服务核验后的结果，并不是微信原始回调入口。
    @PostMapping("/withdrawals/{id}/transfer/result")
    public Map<String, Object> result(@RequestHeader(value = "X-Internal-Key", required = false) String key,
                                      @PathVariable String id, @RequestBody Map<String, Object> body) {
        authorize(key);
        return withdrawals.transferResult(id, body);
    }

    @PostMapping("/withdrawals/{id}/transfer/return-below-minimum")
    public Map<String, Object> returnBelowMinimum(@RequestHeader(value = "X-Internal-Key", required = false) String key,
                                                   @PathVariable String id, @RequestBody Map<String, Object> body) {
        authorize(key);
        return withdrawals.returnBelowMinimum(id, body);
    }
}
