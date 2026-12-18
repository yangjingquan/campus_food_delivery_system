package com.campusfood.rider.controller;

import com.campusfood.rider.common.utils.ServletAuthUtils;
import com.campusfood.rider.domain.dto.WithdrawalRequest;
import com.campusfood.rider.service.IDomainClient;
import com.campusfood.rider.service.IRiderFinanceService;
import com.campusfood.rider.service.IRiderIdentityService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 骑手收益汇总与提现申请控制器。 */
@RestController
@RequestMapping("/api/rider/v1")
public class RiderFinanceController {
    private final IRiderIdentityService identities;
    private final IRiderFinanceService finance;
    private final IDomainClient domain;

    public RiderFinanceController(IRiderIdentityService identities, IRiderFinanceService finance, IDomainClient domain) {
        this.identities = identities;
        this.finance = finance;
        this.domain = domain;
    }

    @GetMapping("/finance")
    public Object finance(HttpServletRequest request) {
        return finance.summary(approved(request));
    }

    @GetMapping("/withdrawals")
    public Object withdrawals(HttpServletRequest request, @RequestParam(defaultValue = "0") int offset) {
        return finance.withdrawals(approved(request), offset);
    }

    @GetMapping("/withdrawals/{id}")
    public Object withdrawal(HttpServletRequest request, @PathVariable String id) {
        return finance.withdrawal(approved(request), id);
    }

    @PostMapping("/withdrawals")
    public Object withdraw(HttpServletRequest request, @RequestBody WithdrawalRequest body) {
        return domain.withdraw(approved(request), body.amountCents(), body.requestKey());
    }

    private String approved(HttpServletRequest request) {
        return identities.approvedRider(identities.authenticate(ServletAuthUtils.bearerToken(request)));
    }
}
