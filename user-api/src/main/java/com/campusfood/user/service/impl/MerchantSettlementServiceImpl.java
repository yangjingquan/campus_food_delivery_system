package com.campusfood.user.service.impl;

import com.campusfood.user.domain.AccountJournal;
import com.campusfood.user.domain.dto.SettlementTiming;
import com.campusfood.user.mapper.AccountJournalMapper;
import com.campusfood.user.mapper.BusinessOrderMapper;
import com.campusfood.user.mapper.FinanceAccountMapper;
import com.campusfood.user.mapper.FinanceDebtMapper;
import com.campusfood.user.mapper.SettlementMapper;
import com.campusfood.user.mapper.UserOrderDetailMapper;
import com.campusfood.user.service.IMerchantSettlementService;
import com.campusfood.user.service.IOrderPricingService;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class MerchantSettlementServiceImpl implements IMerchantSettlementService {
    private final SettlementMapper settlementMapper;
    private final FinanceAccountMapper financeAccountMapper;
    private final FinanceDebtMapper financeDebtMapper;
    private final AccountJournalMapper accountJournalMapper;
    private final BusinessOrderMapper businessOrderMapper;
    private final UserOrderDetailMapper orderDetailMapper;
    private final IOrderPricingService orderPricingService;
    private final TransactionTemplate transactions;

    public MerchantSettlementServiceImpl(SettlementMapper settlementMapper, FinanceAccountMapper financeAccountMapper,
            FinanceDebtMapper financeDebtMapper, AccountJournalMapper accountJournalMapper,
            BusinessOrderMapper businessOrderMapper, UserOrderDetailMapper orderDetailMapper,
            IOrderPricingService orderPricingService, PlatformTransactionManager manager) {
        this.settlementMapper = settlementMapper;
        this.financeAccountMapper = financeAccountMapper;
        this.financeDebtMapper = financeDebtMapper;
        this.accountJournalMapper = accountJournalMapper;
        this.businessOrderMapper = businessOrderMapper;
        this.orderDetailMapper = orderDetailMapper;
        this.orderPricingService = orderPricingService;
        this.transactions = new TransactionTemplate(manager);
    }

    @Override
    @Scheduled(fixedDelayString = "${app.merchant-settlement-scan-ms:60000}", initialDelay = 15000)
    public void scan() {
        long scanAt = System.currentTimeMillis();
        var due = settlementMapper.findDueMerchantOrderIds(scanAt);
        for (String order : due) {
            transactions.executeWithoutResult(status -> credit(order, scanAt));
        }
    }

    private void credit(String id, long scanAt) {
        var rows = settlementMapper.lockDueMerchantOrder(scanAt, id);
        if (rows.isEmpty()) return;
        var order = rows.getFirst();
        String merchant = order.get("merchant_id").toString();
        var settlement = orderPricingService.settlement(id, order);
        var timing = SettlementTiming.from(order);
        long net = settlement.merchantDue();
        long now = System.currentTimeMillis();
        financeAccountMapper.credit(merchant, net);
        insertJournal(merchant, "settlement_credit", id, net, null);
        orderPricingService.recordSettlement(id, "settlement_credit", merchant, settlement, net, now, timing);
        recoverAdvances(merchant, id);
        businessOrderMapper.markWithdrawable(id);
        orderDetailMapper.recordMerchantSettled(id, net, now);
    }

    private void recoverAdvances(String merchant, String order) {
        // 商户余额入账时及时归还已垫付欠款。账户已锁定，与提现扣回使用同一账户锁和欠款顺序。
        long available = financeAccountMapper.findBalanceById(merchant);
        var debts = settlementMapper.lockOutstandingDebts(merchant);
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
