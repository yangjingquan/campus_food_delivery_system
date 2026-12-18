package com.campusfood.rider.service.impl;

import com.campusfood.domain.BusinessStates.Withdrawal;
import com.campusfood.domain.WithdrawalLimits;
import com.campusfood.rider.mapper.RiderFinanceMapper;
import com.campusfood.rider.service.IRiderFinanceService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RiderFinanceServiceImpl implements IRiderFinanceService {
    private final RiderFinanceMapper financeMapper;

    public RiderFinanceServiceImpl(RiderFinanceMapper financeMapper) {
        this.financeMapper = financeMapper;
    }

    @Override
    public Map<String, Object> summary(String rider) {
        long todayStart = LocalDate.now(ZoneId.of("Asia/Shanghai"))
                .atStartOfDay(ZoneId.of("Asia/Shanghai"))
                .toInstant()
                .toEpochMilli();
        var totals = financeMapper.findOrderTotals(todayStart, rider);
        totals.putAll(financeMapper.findRiderAccountBalance(rider).stream().findFirst()
                .orElse(Map.of("availableCents", 0, "frozenCents", 0)));
        totals.put("minimumWithdrawalCents", WithdrawalLimits.MINIMUM_CENTS);
        totals.put("paidOutCents", financeMapper.sumPaidOutCents(rider));
        totals.put("pendingReceiptCount", financeMapper.countPendingReceipt(rider));
        return totals;
    }

    @Override
    public List<Map<String, Object>> withdrawals(String rider, int offset) {
        return financeMapper.listWithdrawals(rider, Math.max(0, offset));
    }

    @Override
    public Map<String, Object> withdrawal(String rider, String id) {
        var rows = financeMapper.findWithdrawal(rider, id);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "提现记录不存在");
        }
        var result = rows.getFirst();
        result.put("timeline", financeMapper.listWithdrawalTimeline(id));
        if (Withdrawal.AWAITING_CONFIRMATION.is(result.get("status"))) {
            var parameters = financeMapper.findConfirmationParameters(id, rider, System.currentTimeMillis() - 120_000L);
            parameters.stream().findFirst().ifPresent(value -> result.put("confirmation", value));
        }
        return result;
    }
}
