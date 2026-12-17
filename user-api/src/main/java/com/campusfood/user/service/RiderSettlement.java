package com.campusfood.user.service;

import com.campusfood.user.dao.AccountJournalMapper;
import com.campusfood.user.dao.FinanceAccountMapper;
import com.campusfood.user.dao.FinanceDebtMapper;
import com.campusfood.user.dao.SettlementDao;
import com.campusfood.user.dao.UserOrderDetailMapper;
import com.campusfood.user.entity.AccountJournal;
import com.campusfood.user.entity.FinanceDebt;
import java.util.Map;
import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class RiderSettlement {
    private final SettlementDao settlementDao;
    private final FinanceAccountMapper financeAccountMapper;
    private final FinanceDebtMapper financeDebtMapper;
    private final AccountJournalMapper accountJournalMapper;
    private final UserOrderDetailMapper orderDetailMapper;
    private final OrderPricing orderPricing;
    private final TransactionTemplate transactions;

    public RiderSettlement(SettlementDao settlementDao, FinanceAccountMapper financeAccountMapper,
            FinanceDebtMapper financeDebtMapper, AccountJournalMapper accountJournalMapper,
            UserOrderDetailMapper orderDetailMapper, OrderPricing orderPricing,
            PlatformTransactionManager manager) {
        this.settlementDao = settlementDao;
        this.financeAccountMapper = financeAccountMapper;
        this.financeDebtMapper = financeDebtMapper;
        this.accountJournalMapper = accountJournalMapper;
        this.orderDetailMapper = orderDetailMapper;
        this.orderPricing = orderPricing;
        this.transactions = new TransactionTemplate(manager);
    }

    @Scheduled(fixedDelayString = "${app.rider-settlement-scan-ms:60000}", initialDelay = 20000)
    public void scan() {
        long scanAt = System.currentTimeMillis();
        var ids = settlementDao.findDueRiderOrderIds(scanAt);
        for (String id : ids) {
            transactions.executeWithoutResult(status -> credit(id, scanAt));
        }
    }

    private void credit(String id, long scanAt) {
        var orders = settlementDao.lockDueRiderOrder(scanAt, id);
        if (orders.isEmpty()) {
            return;
        }
        var order = orders.getFirst();
        String rider = order.get("pickup_rider_id").toString();
        var settlement = orderPricing.settlement(id, order);
        var timing = OrderPricing.Timing.from(order);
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
        orderPricing.recordSettlement(id, "rider_settlement_credit", rider, settlement, due, now, timing);
        orderDetailMapper.recordRiderSettled(id, now, settlement.riderCalculationCommission());
    }

    private void chargeMerchant(Map<String, Object> order, String id, OrderPricing.Settlement settlement, long now,
                                OrderPricing.Timing timing) {
        long due = settlement.riderDue();
        String merchant = order.get("merchant_id").toString();
        long balance = financeAccountMapper.lockMerchantBalance(merchant).stream().findFirst().orElse(0L);
        long debit = Math.min(balance, due);
        if (debit > 0) {
            financeAccountMapper.debit(merchant, debit);
            journal(merchant, "rider_refund_debit", id, -debit);
            orderPricing.recordSettlement(id, "rider_refund_debit", merchant, settlement, -debit, now, timing);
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
            orderPricing.recordSettlement(id, "rider_refund_advance", "SYSTEM_PLATFORM", settlement, -advance, now, timing);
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
