package com.campusfood.user.service.impl;

import com.campusfood.user.domain.AccountJournal;
import com.campusfood.user.domain.FinanceDebt;
import com.campusfood.user.domain.dto.OrderSettlement;
import com.campusfood.user.domain.dto.SettlementTiming;
import com.campusfood.user.mapper.AccountJournalMapper;
import com.campusfood.user.mapper.FinanceAccountMapper;
import com.campusfood.user.mapper.FinanceDebtMapper;
import com.campusfood.user.mapper.SettlementMapper;
import com.campusfood.user.mapper.UserOrderDetailMapper;
import com.campusfood.user.service.IOrderPricingService;
import com.campusfood.user.service.IRiderSettlementService;
import java.util.Map;
import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class RiderSettlementServiceImpl implements IRiderSettlementService {
    private final SettlementMapper settlementMapper;
    private final FinanceAccountMapper financeAccountMapper;
    private final FinanceDebtMapper financeDebtMapper;
    private final AccountJournalMapper accountJournalMapper;
    private final UserOrderDetailMapper orderDetailMapper;
    private final IOrderPricingService orderPricingService;
    private final TransactionTemplate transactions;

    public RiderSettlementServiceImpl(SettlementMapper settlementMapper, FinanceAccountMapper financeAccountMapper,
            FinanceDebtMapper financeDebtMapper, AccountJournalMapper accountJournalMapper,
            UserOrderDetailMapper orderDetailMapper, IOrderPricingService orderPricingService,
            PlatformTransactionManager manager) {
        this.settlementMapper = settlementMapper;
        this.financeAccountMapper = financeAccountMapper;
        this.financeDebtMapper = financeDebtMapper;
        this.accountJournalMapper = accountJournalMapper;
        this.orderDetailMapper = orderDetailMapper;
        this.orderPricingService = orderPricingService;
        this.transactions = new TransactionTemplate(manager);
    }

    @Override
    @Scheduled(fixedDelayString = "${app.rider-settlement-scan-ms:60000}", initialDelay = 20000)
    public void scan() {
        long scanAt = System.currentTimeMillis();
        var ids = settlementMapper.findDueRiderOrderIds(scanAt);
        for (String id : ids) {
            transactions.executeWithoutResult(status -> credit(id, scanAt));
        }
    }

    private void credit(String id, long scanAt) {
        var orders = settlementMapper.lockDueRiderOrder(scanAt, id);
        if (orders.isEmpty()) {
            return;
        }
        var order = orders.getFirst();
        String rider = order.get("pickup_rider_id").toString();
        var settlement = orderPricingService.settlement(id, order);
        var timing = SettlementTiming.from(order);
        long due = settlement.riderDue();
        var riderAccount = financeAccountMapper.lockRiderAccount(rider);
        if (riderAccount.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (settlement.fullyRefunded() && due > 0) {
            chargeMerchant(order, id, settlement, now, timing);
        }
        financeAccountMapper.credit(rider, due);
        journal(rider, "rider_settlement_credit", id, due);
        orderPricingService.recordSettlement(id, "rider_settlement_credit", rider, settlement, due, now, timing);
        orderDetailMapper.recordRiderSettled(id, now, settlement.riderCalculationCommission());
    }

    private void chargeMerchant(Map<String, Object> order, String id, OrderSettlement settlement, long now,
                                SettlementTiming timing) {
        long due = settlement.riderDue();
        String merchant = order.get("merchant_id").toString();
        long balance = financeAccountMapper.lockMerchantBalance(merchant).stream().findFirst().orElse(0L);
        long debit = Math.min(balance, due);
        if (debit > 0) {
            financeAccountMapper.debit(merchant, debit);
            journal(merchant, "rider_refund_debit", id, -debit);
            orderPricingService.recordSettlement(id, "rider_refund_debit", merchant, settlement, -debit, now, timing);
        }
        long advance = due - debit;
        if (advance > 0) {
            // 经营资金的实际垫付单独记账，欠款通过管理端既有的商户提现扣回流程归还。
            var debt = new FinanceDebt();
            debt.setId("RD-" + UUID.randomUUID());
            debt.setOrderId(id);
            debt.setMerchant(order.get("merchant") == null ? null : order.get("merchant").toString());
            debt.setRider(order.get("rider") == null ? null : order.get("rider").toString());
            debt.setRiderDueCents(due);
            debt.setMerchantBalanceCents(balance);
            debt.setPlatformAdvanceCents(advance);
            debt.setNote("已领餐全额退款，平台垫付骑手收入");
            debt.setMerchantAccountId(merchant);
            financeDebtMapper.insert(debt);
            journal("SYSTEM_PLATFORM", "rider_refund_advance", id, -advance);
            orderPricingService.recordSettlement(id, "rider_refund_advance", "SYSTEM_PLATFORM", settlement, -advance, now, timing);
        }
    }

    private void journal(String account, String type, String order, long delta) {
        var entry = new AccountJournal();
        entry.setAccountId(account);
        entry.setEventType(type);
        entry.setReferenceId(order);
        entry.setAvailableDelta(delta);
        entry.setFrozenDelta(0L);
        accountJournalMapper.insert(entry);
    }
}
