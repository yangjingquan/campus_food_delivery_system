package com.campusfood.user.service.impl;

import com.campusfood.domain.BusinessStates.Business;
import com.campusfood.domain.BusinessStates.Fulfillment;
import com.campusfood.domain.BusinessStates.OrderFilter;
import com.campusfood.domain.BusinessStates.Payment;
import com.campusfood.domain.BusinessStates.Refund;
import com.campusfood.domain.BusinessStates.Settlement;
import com.campusfood.domain.PricingRules.Mode;
import com.campusfood.user.domain.BusinessOrder;
import com.campusfood.user.domain.PaymentOrder;
import com.campusfood.user.domain.UserOrderDetail;
import com.campusfood.user.domain.UserOrderItem;
import com.campusfood.user.domain.dto.AddressCoordinates;
import com.campusfood.user.domain.dto.PaymentCredentials;
import com.campusfood.user.mapper.BusinessOrderMapper;
import com.campusfood.user.mapper.OrderMapper;
import com.campusfood.user.mapper.PaymentOrderMapper;
import com.campusfood.user.mapper.RiderDeliveryProofMapper;
import com.campusfood.user.mapper.UserOrderDetailMapper;
import com.campusfood.user.mapper.UserOrderItemMapper;
import com.campusfood.user.mapper.UserProfileMapper;
import com.campusfood.user.service.DeliveryHours;
import com.campusfood.user.service.IAddressService;
import com.campusfood.user.service.IOrderPricingService;
import com.campusfood.user.service.IOrderService;
import com.campusfood.user.service.IWechatConfigurationService;
import com.campusfood.user.service.IWechatPayService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import com.campusfood.domain.ProductOptions;
import com.campusfood.domain.ProductOptions.Choice;

@Service
public class OrderServiceImpl implements IOrderService {
    private static final DateTimeFormatter ORDER_ID_TIME =
        DateTimeFormatter.ofPattern("uuMMddHHmmss", Locale.ROOT).withZone(ZoneId.of("Asia/Shanghai"));
    private static final int ORDER_ID_ATTEMPTS = 8;
    private static final int ORDER_PAGE_SIZE = 10;

    private record Combination(String productId, List<Choice> choices) {}
    private record RequestedLine(Combination key, int quantity, Long expected) {
        String productId() { return key.productId(); }
        String signature() {
            String suffix = key.choices().stream().map(c -> "/" + c.id()).collect(java.util.stream.Collectors.joining());
            return productId() + suffix + ":" + quantity + (expected == null ? "" : "@" + expected);
        }
    }
    private record CatalogLine(String productId, String merchantId, String merchantName, String productName,
                               String description, long priceCents, long boxFeeCents, int stock, int reserved, String businessStatus,
                               long minimumOrderCents, long merchantOrderCode, String merchantAddress) {}
    private record OrderLine(CatalogLine product, int quantity, ProductOptions.Quote quote) {}

    private final UserProfileMapper userProfileMapper;
    private final PaymentOrderMapper paymentOrderMapper;
    private final BusinessOrderMapper businessOrderMapper;
    private final UserOrderDetailMapper orderDetailMapper;
    private final UserOrderItemMapper orderItemMapper;
    private final RiderDeliveryProofMapper deliveryProofMapper;
    private final OrderMapper orderMapper;
    private final IOrderPricingService orderPricingService;
    private final IAddressService addressService;
    private final DeliveryHours deliveryHours;
    @Autowired private IWechatConfigurationService wechatConfigurationService;
    @Autowired private IWechatPayService wechatPayService;
    @Autowired private PlatformTransactionManager transactionManager;
    @Value("${app.payment.mode:disabled}") private String paymentMode;
    @Value("${app.unpaid-timeout-minutes:30}") private int unpaidTimeoutMinutes;

    public OrderServiceImpl(UserProfileMapper userProfileMapper, PaymentOrderMapper paymentOrderMapper,
            BusinessOrderMapper businessOrderMapper, UserOrderDetailMapper orderDetailMapper,
            UserOrderItemMapper orderItemMapper, RiderDeliveryProofMapper deliveryProofMapper,
            OrderMapper orderMapper, IOrderPricingService orderPricingService, IAddressService addressService,
            DeliveryHours deliveryHours) {
        this.userProfileMapper = userProfileMapper;
        this.paymentOrderMapper = paymentOrderMapper;
        this.businessOrderMapper = businessOrderMapper;
        this.orderDetailMapper = orderDetailMapper;
        this.orderItemMapper = orderItemMapper;
        this.deliveryProofMapper = deliveryProofMapper;
        this.orderMapper = orderMapper;
        this.orderPricingService = orderPricingService;
        this.addressService = addressService;
        this.deliveryHours = deliveryHours;
    }

    @Override
    @Transactional
    public Map<String, Object> checkout(long userId, Map<String, Object> body) {
        boolean realPayment = "wechat".equals(paymentMode);
        Long configurationVersion = realPayment ? wechatConfigurationService.currentPaymentVersion() : null;
        if (!"mock".equals(paymentMode) && configurationVersion == null) {
            throw IWechatConfigurationService.paymentUnavailable();
        }
        if (configurationVersion != null) wechatConfigurationService.payment(configurationVersion);
        String fulfillmentType = text(body, "fulfillmentType");
        if (fulfillmentType.isEmpty()) fulfillmentType = "delivery";
        if (!List.of("delivery", "pickup").contains(fulfillmentType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "取餐方式无效");
        }
        boolean pickup = "pickup".equals(fulfillmentType);
        String addressId = pickup ? "" : text(body, "addressId");
        if (!pickup && addressId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择有效的收餐地址");
        }
        Map<String, Object> address = pickup ? Map.of() : addressService.require(userId, addressId);
        List<RequestedLine> requested = parseItems(body.get("items"));
        String requestKey = text(body, "requestKey");
        if (!requestKey.matches("[A-Za-z0-9_-]{8,80}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "下单请求标识无效");
        String remark = text(body, "remark");
        if (remark.length() > 120) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "订单备注最多 120 个字符");
        String tableware = text(body, "tableware");
        if (tableware.length() > 32) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "餐具说明最多 32 个字符");
        String destination = pickup ? "pickup" : addressId;
        // 外卖首品影响配送费，变更首品不能复用另一笔结算的请求编号。
        String firstProductKey = !pickup && requested.size() > 1 ? "|first=" + requested.getFirst().productId() : "";
        String fingerprint = fingerprint(destination + firstProductKey, requested, remark, tableware);
        // 并发重试先锁同一用户，再判断请求编号是否已创建支付单。
        userProfileMapper.lockById(userId);
        List<Map<String, Object>> previous = paymentOrderMapper.lockByUserAndRequestKey(userId, requestKey);
        if (!previous.isEmpty()) {
            Object stored = previous.getFirst().get("request_fingerprint");
            // 升级前的支付单没有记录首品，重试时仍按原快照返回。
            if (!fingerprint.equals(stored) && (firstProductKey.isEmpty()
                    || !fingerprint(destination, requested, remark, tableware).equals(stored))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "该下单请求标识已用于其他购物车，请刷新后重试");
            }
            return checkoutResponse(previous.get(0).get("id").toString());
        }
        // 已有支付单的重试仍返回原单，仅限制新建外卖订单。
        if (!pickup && !deliveryHours.isOpen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "外卖已休息，请在配送时段内下单或选择到店自取");
        }
        var coordinates = pickup ? null : AddressCoordinates.require(address);
        List<OrderLine> lines = lockAndValidate(requested);
        Map<String, List<OrderLine>> grouped = new LinkedHashMap<>();
        for (OrderLine line : lines) grouped.computeIfAbsent(line.product().merchantId(), ignored -> new ArrayList<>()).add(line);
        if (pickup && grouped.size() != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "到店自取仅支持单店下单");
        }
        var pricingByMerchant = orderPricingService.forCheckout(List.copyOf(grouped.keySet()));
        Map<String, Long> subtotals = new LinkedHashMap<>();
        Map<String, Long> deliveryFees = new LinkedHashMap<>();
        Map<String, Long> boxFees = new LinkedHashMap<>();
        long boxTotal = 0;
        long foodTotal = 0;
        long deliveryTotal = 0;
        // 起送价按商户拆单后的商品小计校验，先校验再生成支付单或预占库存。
        for (var entry : grouped.entrySet()) {
            long subtotal = 0;
            long boxFee = 0;
            for (OrderLine line : entry.getValue()) {
                if (!pickup) {
                    boxFee = Math.addExact(boxFee, Math.multiplyExact(line.product().boxFeeCents(), line.quantity()));
                }
                subtotal = Math.addExact(subtotal, Math.multiplyExact(line.quote().priceCents(), line.quantity()));
            }
            CatalogLine product = entry.getValue().getFirst().product();
            if (!pickup && subtotal < product.minimumOrderCents()) {
                String minimum = BigDecimal.valueOf(product.minimumOrderCents(), 2).toPlainString();
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    product.merchantName() + " 的商品金额未达到起送价 ¥" + minimum + "（不含餐盒费和配送费）");
            }
            subtotals.put(entry.getKey(), subtotal);
            boxFees.put(entry.getKey(), boxFee);
            boxTotal = Math.addExact(boxTotal, boxFee);
            foodTotal = Math.addExact(foodTotal, subtotal);
            long delivery = pickup ? 0 : pricingByMerchant.get(entry.getKey()).rules().fee().calculate(subtotal);
            deliveryFees.put(entry.getKey(), delivery);
            deliveryTotal = Math.addExact(deliveryTotal, delivery);
        }
        long total = Math.addExact(Math.addExact(foodTotal, boxTotal), deliveryTotal);
        Object quoted = body.get("expectedTotalCents");
        if (quoted != null && (!(quoted instanceof Number cents) || cents.longValue() != total
                || cents.doubleValue() != total)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "商品价格、餐盒费或配送费有变化，请重新确认");
        }
        if (total <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "订单金额无效");

        // 微信商户订单号最多 32 个字符，同一支付单在重试时始终使用同一个号码。
        String paymentId = realPayment ? UUID.randomUUID().toString().replace("-", "") : "P-" + UUID.randomUUID();
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(Math.max(1, unpaidTimeoutMinutes) * 60L);
        var paymentOrder = new PaymentOrder();
        paymentOrder.setId(paymentId);
        paymentOrder.setUserId(userId);
        paymentOrder.setRequestKey(requestKey);
        paymentOrder.setRequestFingerprint(fingerprint);
        paymentOrder.setAmountCents(total);
        paymentOrder.setStatus(Payment.UNPAID.name());
        paymentOrder.setPaymentMode(paymentMode);
        paymentOrder.setExpiresAt(Timestamp.from(expiresAt));
        paymentOrderMapper.insert(paymentOrder);

        if (realPayment) {
            paymentOrderMapper.setWechatConfigVersion(paymentId, configurationVersion);
        }

        List<Map<String, Object>> merchantOrders = new ArrayList<>();
        for (Map.Entry<String, List<OrderLine>> entry : grouped.entrySet()) {
            List<OrderLine> merchantLines = entry.getValue();
            CatalogLine first = merchantLines.get(0).product();
            long foodCents = subtotals.get(entry.getKey());
            long deliveryFee = deliveryFees.get(entry.getKey());
            var pricing = pricingByMerchant.get(entry.getKey());
            StringBuilder summary = new StringBuilder();
            Map<String, Integer> reservations = new LinkedHashMap<>();
            for (OrderLine line : merchantLines) {
                CatalogLine item = line.product();
                if (!summary.isEmpty()) summary.append("、");
                summary.append(item.productName()).append(" × ").append(line.quantity());
                reservations.merge(item.productId(), line.quantity(), Integer::sum);
            }
            for (var reservation : reservations.entrySet()) {
                int changed = orderMapper.reserveProductStock(reservation.getKey(), reservation.getValue());
                if (changed != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "餐品库存刚刚变化，请重新确认");
            }
            long boxFee = boxFees.get(entry.getKey());
            long merchantTotal = Math.addExact(Math.addExact(foodCents, boxFee), deliveryFee);
            String orderId = insertMerchantOrder(now, paymentId, first, limit(summary.toString(), 490),
                foodCents, boxFee, deliveryFee, merchantTotal, fulfillmentType);
            var detail = new UserOrderDetail();
            detail.setOrderId(orderId);
            detail.setUserId(userId);
            detail.setPaymentId(paymentId);
            detail.setAddressId(pickup ? null : addressId);
            detail.setReceiverName(String.valueOf(address.getOrDefault("name", "")));
            detail.setPhone(String.valueOf(address.getOrDefault("phone", "")));
            detail.setBuilding(String.valueOf(address.getOrDefault("building", "")));
            detail.setRoom(String.valueOf(address.getOrDefault("room", "")));
            detail.setOperationsRuleId(pricing.defaultVersion());
            detail.setFoodRateSnapshot(pricing.rules().food().mode() == Mode.PERCENTAGE
                ? BigDecimal.valueOf(pricing.rules().food().value(), 2) : null);
            detail.setDestinationLatitude(pickup ? null : coordinates.latitude());
            detail.setDestinationLongitude(pickup ? null : coordinates.longitude());
            detail.setPickupAddress(pickup ? first.merchantAddress() : null);
            detail.setMerchantSettlementWaitMinutes(pricing.merchantWaitMinutes());
            detail.setRiderSettlementWaitMinutes(pricing.riderWaitMinutes());
            detail.setOrderRemark(remark);
            detail.setTablewareNote(tableware);
            orderDetailMapper.insert(detail);
            orderPricingService.lock(orderId, pricing);
            for (OrderLine line : merchantLines) {
                CatalogLine item = line.product();
                long amount = Math.multiplyExact(line.quote().priceCents(), line.quantity());
                var orderItem = new UserOrderItem();
                orderItem.setOrderId(orderId);
                orderItem.setProductId(item.productId());
                orderItem.setNameSnapshot(item.productName());
                orderItem.setBasePriceCents(item.priceCents());
                orderItem.setBoxFeeCents(pickup ? 0L : item.boxFeeCents());
                orderItem.setOptionText(line.quote().text());
                orderItem.setPriceCents(line.quote().priceCents());
                orderItem.setQuantity(line.quantity());
                orderItem.setAmountCents(amount);
                orderItemMapper.insert(orderItem);
            }
            merchantOrders.add(Map.of("id", orderId, "merchantId", entry.getKey(), "merchantName", first.merchantName(),
                "foodCents", foodCents, "boxFeeCents", boxFee, "deliveryFeeCents", deliveryFee, "amountCents", merchantTotal,
                "status", "PENDING_PAYMENT", "fulfillmentType", fulfillmentType, "itemCount", merchantLines.stream().mapToInt(OrderLine::quantity).sum()));
        }
        return Map.of("payment", Map.of("id", paymentId, "amountCents", total, "status", "UNPAID", "expiresAt", expiresAt.toEpochMilli(), "mode", paymentMode),
            "merchantOrders", merchantOrders, "foodCents", foodTotal, "boxFeeCents", boxTotal, "deliveryFeeCents", deliveryTotal, "totalCents", total,
            "merchantCount", merchantOrders.size());
    }

    private String insertMerchantOrder(Instant now, String paymentId, CatalogLine merchant, String summary,
            long foodCents, long boxFee, long fee, long total, String fulfillmentType) {
        // 商户短码由数据库分配，转为 36 进制后仍一一对应。
        String shortCode = Long.toString(merchant.merchantOrderCode(), 36).toUpperCase(Locale.ROOT);
        String prefix = ORDER_ID_TIME.format(now) + shortCode;
        for (int attempt = 0; attempt < ORDER_ID_ATTEMPTS; attempt++) {
            int suffix = ThreadLocalRandom.current().nextInt(10_000);
            String orderId = prefix + String.format(Locale.ROOT, "%04d", suffix);
            try {
                // 用订单主键约束处理并发撞号。只重试订单插入，避免重复预占库存。
                var order = new BusinessOrder();
                order.setId(orderId);
                order.setPaymentId(paymentId);
                order.setMerchantId(merchant.merchantId());
                order.setMerchant(merchant.merchantName());
                order.setItems(summary);
                order.setFoodCents(foodCents);
                order.setBoxFeeCents(boxFee);
                order.setDeliveryCents(fee);
                order.setPaidCents(total);
                order.setPaymentStatus(Payment.UNPAID.name());
                order.setFulfillStatus(Fulfillment.PENDING_PAYMENT.name());
                order.setRefundStatus(Refund.NO_AFTER_SALE.name());
                order.setSettlementStatus(Settlement.PENDING_PAYMENT.name());
                order.setAccepted(false);
                order.setPendingRefund(false);
                order.setLocking(false);
                order.setPaymentCount(0);
                order.setPaidAt(0L);
                order.setFulfillmentType(fulfillmentType);
                businessOrderMapper.insert(order);
                return orderId;
            } catch (DuplicateKeyException collision) {
                // 本表的唯一键是订单号，重新生成随机尾号后再尝试。
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "暂时无法分配订单号，请重试");
    }

    private Map<String, Object> checkoutResponse(String paymentId) {
        Map<String, Object> payment = paymentOrderMapper.findSummaryById(paymentId);
        List<Map<String, Object>> orders = orderMapper.listCheckoutMerchantOrders(paymentId);
        long foodCents = orders.stream().mapToLong(row -> ((Number) row.get("foodCents")).longValue()).sum();
        long boxFeeCents = orders.stream().mapToLong(item -> ((Number) item.get("boxFeeCents")).longValue()).sum();
        long deliveryFeeCents = orders.stream().mapToLong(row -> ((Number) row.get("deliveryFeeCents")).longValue()).sum();
        return Map.of("payment", Map.of("id", payment.get("id"), "amountCents", payment.get("amount_cents"), "status", payment.get("status"),
                "expiresAt", ((Timestamp) payment.get("expires_at")).getTime(), "mode", payment.get("payment_mode")),
            "merchantOrders", orders, "foodCents", foodCents, "boxFeeCents", boxFeeCents, "deliveryFeeCents", deliveryFeeCents,
            "totalCents", ((Number) payment.get("amount_cents")).longValue(), "merchantCount", orders.size());
    }

    @Override
    @Transactional
    public Map<String, Object> mockPayment(long userId, String paymentId) {
        if (!"mock".equalsIgnoreCase(paymentMode)) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "当前支付渠道未配置，不能模拟或确认支付");
        Map<String, Object> payment = paymentRow(userId, paymentId, true);
        if (!"mock".equals(payment.get("payment_mode"))) throw IWechatConfigurationService.paymentUnavailable();
        if (Payment.PAYMENT_SUCCEEDED.is(payment.get("status"))) return payment(userId, paymentId);
        if (!Payment.UNPAID.is(payment.get("status"))) throw new ResponseStatusException(HttpStatus.CONFLICT, "支付单已处理");
        long now = System.currentTimeMillis();
        Timestamp expires = (Timestamp) payment.get("expires_at");
        if (expires.toInstant().toEpochMilli() <= now) {
            expireUnpaid(paymentId, now);
            return Map.of("id", paymentId, "status", "CLOSED", "amountCents", payment.get("amount_cents"), "merchantOrders", List.of());
        }
        markPaid(payment, "LOCAL-" + paymentId, now, true);
        return payment(userId, paymentId);
    }

    @Override
    @Transactional
    public void beginWechatPayment(long userId, String id) {
        if (!"wechat".equals(paymentMode)) throw IWechatConfigurationService.paymentUnavailable();
        Map<String, Object> row = paymentRow(userId, id, true);
        checkCanPrepare(row);
        // 下单请求可能在网络超时后仍被微信受理，必须先持久化尝试标记。
        paymentOrderMapper.markWechatStarted(id);
    }

    @Override
    @Transactional
    public Map<String, String> prepareWechatPayment(long userId, String id) {
        if (!"wechat".equals(paymentMode)) throw IWechatConfigurationService.paymentUnavailable();
        Map<String, Object> row = paymentRow(userId, id, true);
        checkCanPrepare(row);
        Instant expiry = ((Timestamp) row.get("expires_at")).toInstant();
        var config = paymentConfig(row);
        String openid = userProfileMapper.findOpenidByAppId(userId, config.appId());
        if (openid == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "支付单所属小程序已变更，请核实订单状态");
        }
        String prepayId = (String) row.get("prepay_id");
        if (prepayId == null) {
            prepayId = wechatPayService.prepay(config, id, openid, ((Number) row.get("amount_cents")).longValue(), expiry);
            paymentOrderMapper.setPrepayId(id, prepayId);
        }
        return wechatPayService.parameters(config, prepayId);
    }

    private void checkCanPrepare(Map<String, Object> row) {
        if (!"wechat".equals(row.get("payment_mode")) || !Payment.UNPAID.is(row.get("status"))
                || !Instant.now().isBefore(((Timestamp) row.get("expires_at")).toInstant())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "支付单已处理或超时，请刷新支付状态");
        }
    }

    @Override
    @Transactional
    public Map<String, Object> syncPayment(long userId, String id) {
        Map<String, Object> row = paymentRow(userId, id, true);
        if (Boolean.TRUE.equals(row.get("wechat_started")) && Payment.UNPAID.is(row.get("status"))) {
            var config = paymentConfig(row);
            reconcile(row, config, wechatPayService.query(config, id));
        }
        return payment(userId, id);
    }

    @Override
    @Transactional
    public void wechatNotification(String timestamp, String nonce, String serial, String signature, String body) {
        Long version = wechatConfigurationService.currentPaymentVersion();
        if (version == null) throw IWechatConfigurationService.paymentUnavailable();
        JsonNode result = wechatPayService.notification(wechatConfigurationService.payment(version), timestamp, nonce, serial, signature, body);
        String id = result.path("out_trade_no").asText();
        List<Map<String, Object>> locked = paymentOrderMapper.lockById(id);
        if (locked.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "支付单不存在");
        Map<String, Object> row = locked.get(0);
        if (!reconcile(row, paymentConfig(row), result)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "微信支付通知状态无效");
        }
    }

    private PaymentCredentials paymentConfig(Map<String, Object> row) {
        if (!"wechat".equals(row.get("payment_mode")) || !(row.get("wechat_config_version") instanceof Number version)) {
            throw IWechatConfigurationService.paymentUnavailable();
        }
        return wechatConfigurationService.payment(version.longValue());
    }

    private boolean reconcile(Map<String, Object> row, PaymentCredentials config, JsonNode result) {
        if (!"SUCCESS".equals(result.path("trade_state").asText())) return false;
        var amount = result.path("amount");
        String transactionId = result.path("transaction_id").asText();
        if (!row.get("id").equals(result.path("out_trade_no").asText())
                || !config.appId().equals(result.path("appid").asText())
                || !config.merchant().equals(result.path("mchid").asText())
                || !"CNY".equals(amount.path("currency").asText())
                || amount.path("total").asLong(-1) != ((Number) row.get("amount_cents")).longValue()
                || !transactionId.matches("[0-9]{1,64}")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "微信支付凭据与订单不匹配");
        }
        long paidAt = java.time.OffsetDateTime.parse(result.path("success_time").asText()).toInstant().toEpochMilli();
        markPaid(row, transactionId, paidAt, false);
        return true;
    }

    private void markPaid(Map<String, Object> row, String transactionId, long now, boolean mock) {
        String paymentId = (String) row.get("id");
        if (Payment.PAYMENT_SUCCEEDED.is(row.get("status")) && transactionId.equals(row.get("transaction_id"))) return;
        int changed = paymentOrderMapper.markPaid(paymentId, now, transactionId);
        if (changed != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "支付状态已变化，请刷新订单");
        List<String> orderIds = businessOrderMapper.listIdsByPaymentIdOrdered(paymentId);
        for (String orderId : orderIds) {
            businessOrderMapper.markPaid(orderId, (mock ? Payment.MOCK_PAYMENT_SUCCEEDED : Payment.PAYMENT_SUCCEEDED).name(), now);
            for (UserOrderItem item : orderItemMapper.listProductQuantities(orderId)) {
                int quantity = item.getQuantity();
                int inventoryChanged = orderMapper.deductPaidProductStock(item.getProductId(), quantity);
                if (inventoryChanged != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "库存状态变化，支付订单已锁定，请联系平台核实");
            }
        }
    }

    @Override
    public Map<String, Object> payment(long userId, String paymentId) {
        Map<String, Object> row = paymentRow(userId, paymentId, false);
        List<Map<String, Object>> orders = orderMapper.listPaymentMerchantOrders(paymentId);
        long foodCents = orders.stream().mapToLong(item -> ((Number) item.get("foodCents")).longValue()).sum();
        long boxFeeCents = orders.stream().mapToLong(item -> ((Number) item.get("boxFeeCents")).longValue()).sum();
        long deliveryFeeCents = orders.stream().mapToLong(item -> ((Number) item.get("deliveryFeeCents")).longValue()).sum();
        return Map.of("id", row.get("id"), "amountCents", row.get("amount_cents"), "status", row.get("status"),
            "expiresAt", ((Timestamp) row.get("expires_at")).getTime(), "mode", row.get("payment_mode"), "merchantOrders", orders,
            "foodCents", foodCents, "boxFeeCents", boxFeeCents, "deliveryFeeCents", deliveryFeeCents, "merchantCount", orders.size());
    }

    @Override
    public Map<String, Object> list(long userId, OrderFilter filter, int page) {
        if (page < 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "页码必须从 1 开始");
        long offset = (page - 1L) * ORDER_PAGE_SIZE;
        // 待支付按支付单分页，已支付或已关闭按商户订单分页。多取一条判断是否还有下一页。
        var rows = orderMapper.listOrderPageRows(userId, filter.name(), ORDER_PAGE_SIZE + 1, offset);

        Map<String, List<Map<String, Object>>> entries = new LinkedHashMap<>();
        for (var row : rows) {
            entries.computeIfAbsent(row.get("entryId").toString(), ignored -> new ArrayList<>()).add(row);
        }
        var pageRows = entries.values().stream().limit(ORDER_PAGE_SIZE).map(OrderServiceImpl::listEntry).toList();
        return Map.of("rows", pageRows, "page", page, "pageSize", ORDER_PAGE_SIZE,
            "hasMore", entries.size() > ORDER_PAGE_SIZE);
    }

    private static Map<String, Object> listEntry(List<Map<String, Object>> orders) {
        var entry = new LinkedHashMap<>(orders.getFirst());
        entry.remove("entryId");
        if (!Payment.UNPAID.is(entry.get("mergedPaymentStatus"))) return entry;
        entry.put("id", entry.get("paymentId"));
        entry.put("isPayment", true);
        if (orders.size() > 1) {
            entry.put("merchantName", "合并支付 · " + orders.size() + " 家商户");
            entry.put("items", String.join("、", orders.stream().map(row -> (String) row.get("items")).toList()));
            for (String amount : List.of("foodCents", "boxFeeCents", "deliveryFeeCents", "paidCents")) {
                entry.put(amount, orders.stream().mapToLong(row -> ((Number) row.get(amount)).longValue()).sum());
            }
        }
        return entry;
    }

    @Override
    public Map<String, Object> detail(long userId, String orderId) {
        List<Map<String, Object>> rows = orderMapper.findOrderDetail(userId, orderId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在");
        Map<String, Object> result = new LinkedHashMap<>(rows.get(0));
        result.put("items", orderMapper.listOrderDetailItems(orderId));
        result.put("aftersales", orderMapper.listOrderDetailAftersales(orderId));
        result.put("locationAvailable", Fulfillment.DELIVERING.is(result.get("fulfillStatus")));
        result.put("deliveryPhotoAvailable", "delivery".equals(result.get("fulfillmentType"))
            && Fulfillment.COMPLETED.is(result.get("fulfillStatus"))
            && deliveryProofMapper.existsByOrderId(orderId));
        return result;
    }

    @Override
    @Transactional
    public boolean expireUnpaid(String paymentId, long now) {
        List<Map<String, Object>> rows = paymentOrderMapper.lockById(paymentId);
        if (rows.isEmpty() || !Payment.UNPAID.is(rows.get(0).get("status")) || ((Timestamp) rows.get(0).get("expires_at")).getTime() > now) return false;
        Map<String, Object> row = rows.get(0);
        if (Boolean.TRUE.equals(row.get("wechat_started"))) {
            var config = paymentConfig(row);
            JsonNode remote = wechatPayService.query(config, paymentId);
            if (reconcile(row, config, remote)) return false;
            String state = remote.path("trade_state").asText();
            // 微信未确认关单时不能释放库存，避免用户已经扣款但订单被关闭。
            if ("NOTPAY".equals(state)) wechatPayService.close(config, paymentId);
            else if (!"CLOSED".equals(state) && !"ORDER_NOT_EXIST".equals(remote.path("code").asText())) return false;
        }
        paymentOrderMapper.closeUnpaid(paymentId);
        List<String> orderIds = businessOrderMapper.listIdsByPaymentId(paymentId);
        for (String orderId : orderIds) {
            releaseReservations(orderId);
            businessOrderMapper.closeUnpaid(orderId, now);
        }
        return true;
    }

    @Override
    @Scheduled(fixedDelayString = "${app.unpaid-scan-ms:30000}", initialDelayString = "${app.unpaid-initial-delay-ms:5000}")
    public void expireUnpaidOrders() {
        List<String> expired = orderMapper.findExpiredUnpaidPaymentIds();
        long now = System.currentTimeMillis();
        var transactions = new TransactionTemplate(transactionManager);
        for (String paymentId : expired) {
            try {
                transactions.executeWithoutResult(status -> expireUnpaid(paymentId, now));
            } catch (RuntimeException error) {
                LoggerFactory.getLogger(OrderServiceImpl.class).warn("支付单关单未确认，保留库存，稍后重试：{}", paymentId);
            }
        }
    }

    private List<OrderLine> lockAndValidate(List<RequestedLine> requested) {
        List<RequestedLine> sorted = requested.stream().sorted((a, b) -> a.productId().compareTo(b.productId())).toList();
        Map<String, CatalogLine> products = new LinkedHashMap<>();
        Map<String, List<ProductOptions.Group>> configs = new LinkedHashMap<>();
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (RequestedLine request : sorted) totals.merge(request.productId(), request.quantity(), Integer::sum);
        for (RequestedLine request : sorted) {
            if (products.containsKey(request.productId())) continue;
            List<Map<String, Object>> found = orderMapper.lockProductForCheckout(request.productId());
            if (found.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "商品已下架或不存在，请刷新菜单");
            Map<String, Object> row = found.get(0);
            if (!request.productId().equals(row.get("id"))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "餐品编号无效");
            configs.put(request.productId(), ProductOptions.read(row.get("option_groups")));
            CatalogLine product = new CatalogLine(
                String.valueOf(row.get("id")), String.valueOf(row.get("merchant_id")),
                String.valueOf(row.get("merchant_name")), String.valueOf(row.get("product_name")),
                row.get("description") == null ? null : row.get("description").toString(),
                ((Number) row.get("price_cents")).longValue(), ((Number) row.getOrDefault("box_fee_cents", 0L)).longValue(),
                ((Number) row.get("stock")).intValue(),
                ((Number) row.get("reserved")).intValue(),
                String.valueOf(row.get("business_status")),
                ((Number) row.get("minimum_order_cents")).longValue(),
                ((Number) row.get("order_code")).longValue(),
                row.get("address") == null ? null : row.get("address").toString());
            if (!Business.STORE_OPEN.is(product.businessStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, product.merchantName() + " 当前已打烊");
            if (product.stock() - product.reserved() < totals.get(request.productId())) throw new ResponseStatusException(HttpStatus.CONFLICT, product.productName() + " 库存不足");
            products.put(product.productId(), product);
        }
        return requested.stream().map(line -> {
            CatalogLine product = products.get(line.productId());
            try {
                var quote = ProductOptions.quote(product.priceCents(), configs.get(line.productId()), line.key().choices());
                if (line.expected() != null && line.expected() != quote.priceCents()) {
                    throw new IllegalArgumentException("价格已变化，请重新确认");
                }
                return new OrderLine(product, line.quantity(), quote);
            } catch (IllegalArgumentException error) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, product.productName() + " " + error.getMessage());
            }
        }).toList();
    }

    private static List<RequestedLine> parseItems(Object value) {
        if (!(value instanceof List<?> raw) || raw.isEmpty() || raw.size() > 50) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "每次结算请选择 1 至 50 行餐品");
        Map<Combination, RequestedLine> merged = new LinkedHashMap<>();
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (Object item : raw) {
            if (!(item instanceof Map<?, ?> map)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "购物车餐品格式无效");
            String id = map.get("productId") == null ? "" : map.get("productId").toString().trim();
            int quantity;
            try { quantity = Integer.parseInt(String.valueOf(map.get("quantity"))); }
            catch (Exception exception) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "餐品数量无效"); }
            if (id.isBlank() || quantity < 1 || quantity > 99) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "餐品或数量无效");
            if (totals.merge(id, quantity, Integer::sum) > 99) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "单种餐品数量不能超过 99 份");
            }
            try {
                Combination key = new Combination(id, ProductOptions.choices(map.get("choices")));
                Long expected = map.containsKey("expectedUnitCents") ? Long.valueOf(String.valueOf(map.get("expectedUnitCents"))) : null;
                if (!key.choices().isEmpty() && expected == null) throw new IllegalArgumentException("请确认餐品价格");
                RequestedLine last = merged.get(key);
                if (last != null && !java.util.Objects.equals(expected, last.expected())) throw new IllegalArgumentException("餐品价格不一致");
                merged.put(key, new RequestedLine(key, quantity + (last == null ? 0 : last.quantity()), expected));
            } catch (IllegalArgumentException error) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, error.getMessage());
            }
        }
        return List.copyOf(merged.values());
    }

    @Override
    @Transactional
    public void releaseReservations(String orderId) {
        for (UserOrderItem item : orderItemMapper.listProductQuantities(orderId)) {
            orderMapper.releaseProductReservation(item.getProductId(), item.getQuantity());
        }
    }

    private Map<String, Object> paymentRow(long userId, String paymentId, boolean lock) {
        List<Map<String, Object>> rows = paymentOrderMapper.findByIdAndUserId(paymentId, userId, lock);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "支付单不存在");
        return rows.get(0);
    }

    private static String text(Map<String, Object> body, String key) { return body.get(key) == null ? "" : body.get(key).toString().trim(); }

    private static String fingerprint(String addressId, List<RequestedLine> lines, String remark, String tableware) {
        try {
            String extra = (remark.isEmpty() && tableware.isEmpty()) ? "" : ("|" + remark + "|" + tableware);
            String canonical = addressId + "|" + lines.stream().map(RequestedLine::signature)
                .sorted().collect(java.util.stream.Collectors.joining("|")) + extra;
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }

    private static String limit(String value, int length) { return value.length() <= length ? value : value.substring(0, length); }
}
