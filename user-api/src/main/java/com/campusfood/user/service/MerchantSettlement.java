package com.campusfood.user.service;

import com.campusfood.user.dao.AccountJournalMapper;
import com.campusfood.user.dao.BusinessOrderMapper;
import com.campusfood.user.dao.FinanceAccountMapper;
import com.campusfood.user.dao.FinanceDebtMapper;
import com.campusfood.user.dao.SettlementDao;
import com.campusfood.user.dao.UserOrderDetailMapper;
import com.campusfood.user.entity.AccountJournal;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class MerchantSettlement {
    private final SettlementDao settlementDao;
    private final FinanceAccountMapper financeAccountMapper;
    private final FinanceDebtMapper financeDebtMapper;
    private final AccountJournalMapper accountJournalMapper;
    private final BusinessOrderMapper businessOrderMapper;
    private final UserOrderDetailMapper orderDetailMapper;
    private final OrderPricing orderPricing;
    private final TransactionTemplate transactions;

    public MerchantSettlement(SettlementDao settlementDao, FinanceAccountMapper financeAccountMapper,
            FinanceDebtMapper financeDebtMapper, AccountJournalMapper accountJournalMapper,
            BusinessOrderMapper businessOrderMapper, UserOrderDetailMapper orderDetailMapper,
            OrderPricing orderPricing, PlatformTransactionManager manager) {
        this.settlementDao = settlementDao;
        this.financeAccountMapper = financeAccountMapper;
        this.financeDebtMapper = financeDebtMapper;
        this.accountJournalMapper = accountJournalMapper;
        this.businessOrderMapper = businessOrderMapper;
        this.orderDetailMapper = orderDetailMapper;
        this.orderPricing = orderPricing;
        this.transactions = new TransactionTemplate(manager);
    }

    @Scheduled(fixedDelayString = "${app.merchant-settlement-scan-ms:60000}", initialDelay = 15000)
    public void scan() {
        long scanAt = System.currentTimeMillis();
        var due = settlementDao.findDueMerchantOrderIds(scanAt);
        for (String order : due) {
            transactions.executeWithoutResult(status -> credit(order, scanAt));
        }
    }

    private void credit(String id, long scanAt) {
        var rows = settlementDao.lockDueMerchantOrder(scanAt, id);
        if (rows.isEmpty()) return;
        var order = rows.getFirst();
        String merchant = order.get("merchant_id").toString();
        var settlement = orderPricing.settlement(id, order);
        var timing = OrderPricing.Timing.from(order);
        long net = settlement.merchantDue();
        long now = System.currentTimeMillis();
        financeAccountMapper.credit(merchant, net);
        insertJournal(merchant, "settlement_credit", id, net, null);
        orderPricing.recordSettlement(id, "settlement_credit", merchant, settlement, net, now, timing);
        recoverAdvances(merchant, id);
        businessOrderMapper.markWithdrawable(id);
        orderDetailMapper.recordMerchantSettled(id, net, now);
    }

    private void recoverAdvances(String merchant, String order) {
        // 商户余额入账时及时归还已垫付欠款。账户已锁定，与提现扣回使用同一账户锁和欠款顺序。
        long available = financeAccountMapper.findBalanceById(merchant);
        var debts = settlementDao.lockOutstandingDebts(merchant);
        for (var debt : debts) {
            long recovered = Math.min(available, ((Number) debt.get("outstanding")).longValue());
            if (recovered == 0) {
                return;
            }
            String id = debt.get("id").toString();
            financeDebtMapper.addRecovered(id, recovered);
            financeAccountMapper.debit(merchant, recovered);
            financeAccountMapper.creditPlatform(recovered);
            String reference = UUID.nameUUIDFromBytes((order + ":" + id)
                .getBytes(StandardCharsets.UTF_8)).toString();
            insertJournal(merchant, "debt_recover", reference, -recovered, id);
            insertJournal("SYSTEM_PLATFORM", "debt_receive", reference, recovered, id);
            available -= recovered;
        }
    }

    private void insertJournal(String accountId, String eventType, String referenceId, long availableDelta, String debtId) {
        var journal = new AccountJournal();
        journal.setAccountId(accountId);
        journal.setEventType(eventType);
        journal.setReferenceId(referenceId);
        journal.setAvailableDelta(availableDelta);
        journal.setFrozenDelta(0L);
        journal.setDebtId(debtId);
        accountJournalMapper.insert(journal);
    }
}
