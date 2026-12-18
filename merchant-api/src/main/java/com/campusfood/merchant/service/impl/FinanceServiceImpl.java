package com.campusfood.merchant.service.impl;

import com.campusfood.domain.WithdrawalLimits;
import com.campusfood.merchant.common.utils.Inputs;
import com.campusfood.merchant.mapper.FinanceMapper;
import com.campusfood.merchant.service.IFinanceService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FinanceServiceImpl implements IFinanceService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final FinanceMapper financeMapper;

    public FinanceServiceImpl(FinanceMapper financeMapper) {
        this.financeMapper = financeMapper;
    }

    @Override
    public Map<String, Object> summary(String merchant, int days, long identityId) {
        int period = days == 30 ? 30 : days == 7 ? 7 : 1;
        long from = LocalDate.now(BUSINESS_ZONE).minusDays(period - 1L).atStartOfDay(BUSINESS_ZONE)
                .toInstant().toEpochMilli();
        var sales = financeMapper.summarizeSales(merchant, from);
        var account = financeMapper.findMerchantAccount(merchant).stream().findFirst()
                .orElse(Map.of("availableCents", 0, "frozenCents", 0));
        var debt = financeMapper.sumMerchantDebt(merchant);
        return Map.of("sales", sales, "account", account, "debtCents", debt, "merchantId", merchant,
                "minimumWithdrawalCents", WithdrawalLimits.MINIMUM_CENTS,
                "withdrawalIdentityId", Long.toString(identityId));
    }

    @Override
    public List<Map<String, Object>> records(String merchant, String kind, long identityId) {
        return switch (kind) {
            case "withdrawals" -> financeMapper.listWithdrawals(System.currentTimeMillis() - 120_000L,
                    identityId, merchant);
            case "settlements" -> financeMapper.listSettlements(merchant);
            case "debts" -> financeMapper.listDebts(merchant);
            case "ledger" -> financeMapper.listLedger(merchant);
            default -> throw Inputs.invalid("未知财务记录类型");
        };
    }

    @Override
    public Map<String, Object> withdrawalConfirmation(String merchant, long identityId, String withdrawalId) {
        return financeMapper.findWithdrawalConfirmation(withdrawalId, merchant, identityId,
                        System.currentTimeMillis() - 120_000L)
                .stream().findFirst().orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT, "暂时无法确认收款，请刷新提现记录"));
    }
}
