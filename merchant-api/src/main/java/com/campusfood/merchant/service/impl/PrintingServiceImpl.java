package com.campusfood.merchant.service.impl;

import com.campusfood.domain.BusinessStates.Fulfillment;
import com.campusfood.merchant.common.exception.PrintException;
import com.campusfood.merchant.common.utils.Inputs;
import com.campusfood.merchant.common.utils.ReceiptFormatter;
import com.campusfood.merchant.mapper.MerchantPrintJobMapper;
import com.campusfood.merchant.mapper.PrintJobMapper;
import com.campusfood.merchant.service.IOrderService;
import com.campusfood.merchant.service.IPrinterCredentialsService;
import com.campusfood.merchant.service.IPrintingService;
import com.campusfood.merchant.service.ISpyunClient;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/** 持久化任务将接单结果与打印平台故障隔离，结果不明的提交交由商户确认补打。 */
@Service
public class PrintingServiceImpl implements IPrintingService {
    private final PrintJobMapper printJobMapper;
    private final MerchantPrintJobMapper merchantPrintJobMapper;
    private final IOrderService orders;
    private final IPrinterCredentialsService credentials;
    private final ISpyunClient cloud;
    private final ReceiptFormatter formatter;
    private final TransactionTemplate transactions;

    public PrintingServiceImpl(PrintJobMapper printJobMapper, MerchantPrintJobMapper merchantPrintJobMapper,
            IOrderService orders, IPrinterCredentialsService credentials,
            ISpyunClient cloud, ReceiptFormatter formatter, TransactionTemplate transactions) {
        this.printJobMapper = printJobMapper;
        this.merchantPrintJobMapper = merchantPrintJobMapper;
        this.orders = orders;
        this.credentials = credentials;
        this.cloud = cloud;
        this.formatter = formatter;
        this.transactions = transactions;
    }

    @Override
    public Map<String, Object> device(String merchant) {
        return credentials.status(merchant);
    }

    @Override
    public Map<String, Object> bind(String merchant) {
        try {
            cloud.bind(credentials.load(merchant));
            return Map.of("configured", true, "message", "本店设备已连接商鹏云，接单后自动提交小票");
        } catch (PrintException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, e.getMessage());
        }
    }

    /** 在请求接单前提交意图，接单响应丢失时后台仍可根据已提交的订单状态执行打印。 */
    @Override
    public void prepareAcceptance(String merchant, String orderId) {
        var order = orders.detail(merchant, orderId);
        if (!Fulfillment.AWAITING_MERCHANT.is(order.get("status")) && !Fulfillment.PREPARING_FOOD.is(order.get("status"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "当前订单状态不可接单");
        }
        if (Fulfillment.AWAITING_MERCHANT.is(order.get("status"))) {
            insert(merchant, orderId, "auto:" + orderId);
        }
    }

    @Override
    public Map<String, Object> reprint(String merchant, String orderId, Map<String, Object> body) {
        String key = Inputs.text(body, "requestKey", "补打申请编号", 64, true);
        if (!key.matches("[A-Za-z0-9_-]{8,64}")) throw Inputs.invalid("补打申请编号无效");
        return transactions.execute(transaction -> {
            // 以订单行串行化同一订单的不同补打申请，避免双击和多端操作重复排队。
            var owned = printJobMapper.lockOwnedOrder(orderId, merchant);
            if (owned.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在");

            var existing = printJobMapper.findJobByRequestKey(merchant, "manual:" + key);
            if (!existing.isEmpty()) {
                if (!orderId.equals(existing.getFirst().get("orderId"))) throw Inputs.invalid("补打申请编号已用于其他订单");
                return existing.getFirst();
            }
            orders.ticket(merchant, orderId);
            var active = printJobMapper.findActiveJobs(merchant, orderId);
            if (!active.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "该订单正在排队或提交打印，请刷新小票状态");
            formatter.format(orders.receipt(merchant, orderId));
            credentials.load(merchant);
            insert(merchant, orderId, "manual:" + key);
            var result = printJobMapper.findJobByRequestKey(merchant, "manual:" + key).getFirst();
            if (!orderId.equals(result.get("orderId"))) throw Inputs.invalid("补打申请编号已用于其他订单");
            return result;
        });
    }

    @Override
    public Map<String, Object> latest(String merchant, String orderId) {
        var jobs = printJobMapper.findLatestJob(merchant, orderId);
        return jobs.isEmpty() ? Map.of("status", "none", "message", "尚无打印任务") : jobs.getFirst();
    }

    private void insert(String merchant, String orderId, String key) {
        long now = System.currentTimeMillis();
        printJobMapper.insertJobIfAbsent(UUID.randomUUID().toString(), merchant, orderId, key, now, now);
    }

    @Override
    @Scheduled(fixedDelay = 2000)
    public void process() {
        long cutoff = System.currentTimeMillis() - 120_000;
        // 商鹏接口没有幂等键。进程异常后的提交不能自动重发，以免多出一份小票。
        merchantPrintJobMapper.markStaleSendingUnknown(System.currentTimeMillis(), cutoff);
        printJobMapper.failUnacceptedOrClosedWaitingJobs(System.currentTimeMillis(), cutoff);
        var jobs = printJobMapper.listWaitingReadyJobs();
        for (var job : jobs) execute(job);
    }

    private void execute(Map<String, Object> job) {
        String id = job.get("id").toString();
        int claimed = merchantPrintJobMapper.claimWaitingJob(System.currentTimeMillis(), id);
        if (claimed == 0) return;
        String merchant = job.get("merchantId").toString();
        String status = "failed";
        String message;
        String providerId = "";
        try {
            var device = credentials.load(merchant);
            String content = formatter.format(orders.receipt(merchant, job.get("orderId").toString()));
            cloud.bind(device);
            providerId = cloud.print(device, content);
            status = "submitted";
            message = "已提交商鹏云，请查看打印机出纸情况";
        } catch (PrintException e) {
            status = e.uncertain() ? "unknown" : "failed";
            message = e.getMessage();
        } catch (ResponseStatusException e) {
            message = e.getReason();
        } catch (RuntimeException e) {
            // 不将数据库或上游异常细节返回小程序。
            message = "生成小票失败，请刷新订单并核对设备配置后补打";
        }
        merchantPrintJobMapper.completeSendingJob(status, message, providerId, System.currentTimeMillis(), id);
    }
}
