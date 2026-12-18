package com.campusfood.merchant.controller;

import com.campusfood.merchant.common.utils.ServletAuthUtils;
import com.campusfood.merchant.service.IDomainClient;
import com.campusfood.merchant.service.IFinanceService;
import com.campusfood.merchant.service.ISessionService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 商户财务汇总、账本与提现控制器。 */
@RestController
@RequestMapping("/api/merchant/v1")
public class MerchantFinanceController {
    private final ISessionService sessions;
    private final IFinanceService finance;
    private final IDomainClient domain;

    public MerchantFinanceController(ISessionService sessions, IFinanceService finance, IDomainClient domain) {
        this.sessions = sessions;
        this.finance = finance;
        this.domain = domain;
    }

    @GetMapping("/finance")
    public Map<String, Object> finance(HttpServletRequest request, @RequestParam(defaultValue = "1") int days) {
        var identity = sessions.require(ServletAuthUtils.bearerToken(request));
        return finance.summary(identity.approvedStore(), days, identity.id());
    }

    @GetMapping("/finance/{kind}")
    public List<Map<String, Object>> financeRecords(HttpServletRequest request, @PathVariable String kind) {
        var identity = sessions.require(ServletAuthUtils.bearerToken(request));
        return finance.records(identity.approvedStore(), kind, identity.id());
    }

    @PostMapping("/finance/withdrawals")
    public Map<String, Object> withdraw(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        var identity = sessions.require(ServletAuthUtils.bearerToken(request));
        return domain.withdraw(identity.approvedStore(), identity.id(), body);
    }

    @GetMapping("/finance/withdrawals/{id}/confirmation")
    public ResponseEntity<Map<String, Object>> withdrawalConfirmation(HttpServletRequest request,
            @PathVariable String id) {
        var identity = sessions.require(ServletAuthUtils.bearerToken(request));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(finance.withdrawalConfirmation(identity.approvedStore(), identity.id(), id));
    }
}
