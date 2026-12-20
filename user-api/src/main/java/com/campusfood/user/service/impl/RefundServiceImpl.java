package com.campusfood.user.service.impl;

import com.campusfood.domain.BusinessStates.Fulfillment;
import com.campusfood.domain.BusinessStates.Payment;
import com.campusfood.domain.BusinessStates.Refund;
import com.campusfood.domain.BusinessStates.RefundChannel;
import com.campusfood.domain.BusinessStates.RefundEvent;
import com.campusfood.domain.BusinessStates.RefundOperator;
import com.campusfood.domain.InlinePhoto;
import com.campusfood.user.domain.RefundRecord;
import com.campusfood.user.domain.UserAfterSaleEvent;
import com.campusfood.user.domain.UserOrderItem;
import com.campusfood.user.domain.UserRefundDetail;
import com.campusfood.user.domain.UserRefundPhoto;
import com.campusfood.user.domain.vo.RefundPhotoVo;
import com.campusfood.user.mapper.BusinessOrderMapper;
import com.campusfood.user.mapper.DeliveryLocationMapper;
import com.campusfood.user.mapper.PaymentOrderMapper;
import com.campusfood.user.mapper.RefundMapper;
import com.campusfood.user.mapper.RefundRecordMapper;
import com.campusfood.user.mapper.UserAfterSaleEventMapper;
import com.campusfood.user.mapper.UserOrderItemMapper;
import com.campusfood.user.mapper.UserRefundDetailMapper;
import com.campusfood.user.mapper.UserRefundPhotoMapper;
import com.campusfood.user.service.IRefundService;
import com.campusfood.user.service.IWechatConfigurationService;
import com.campusfood.user.service.IWechatPayService;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;

@Service
public class RefundServiceImpl implements IRefundService {
    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;
    private static final long REFUND_INTERVAL_MILLIS = 60_000L;
    private final RefundMapper refundMapper;
    private final RefundRecordMapper refundRecordMapper;
    private final UserRefundDetailMapper refundDetailMapper;
    private final UserRefundPhotoMapper refundPhotoMapper;
    private final UserAfterSaleEventMapper afterSaleEventMapper;
    private final BusinessOrderMapper businessOrderMapper;
    private final PaymentOrderMapper paymentOrderMapper;
    private final UserOrderItemMapper orderItemMapper;
    private final DeliveryLocationMapper deliveryLocationMapper;
    @Autowired private IWechatConfigurationService wechatConfigurationService;
    @Autowired private IWechatPayService wechatPayService;
    @Autowired private PlatformTransactionManager transactionManager;
    @Value("${app.payment.mode:disabled}") private String paymentMode;

    public RefundServiceImpl(RefundMapper refundMapper, RefundRecordMapper refundRecordMapper,
            UserRefundDetailMapper refundDetailMapper, UserRefundPhotoMapper refundPhotoMapper,
            UserAfterSaleEventMapper afterSaleEventMapper, BusinessOrderMapper businessOrderMapper,
            PaymentOrderMapper paymentOrderMapper, UserOrderItemMapper orderItemMapper,
            DeliveryLocationMapper deliveryLocationMapper) {
        this.refundMapper = refundMapper;
        this.refundRecordMapper = refundRecordMapper;
        this.refundDetailMapper = refundDetailMapper;
        this.refundPhotoMapper = refundPhotoMapper;
        this.afterSaleEventMapper = afterSaleEventMapper;
        this.businessOrderMapper = businessOrderMapper;
        this.paymentOrderMapper = paymentOrderMapper;
        this.orderItemMapper = orderItemMapper;
        this.deliveryLocationMapper = deliveryLocationMapper;
    }

    @Override
    @Transactional
    public Map<String, Object> apply(long userId, String orderId, Map<String, Object> body) {
        Map<String, Object> order = lockedOrder(userId, orderId);
        if (!Payment.PAYMENT_SUCCEEDED.is(order.get("mergedPaymentStatus"))
                || order.get("rider_settled_at") != null
                || isSettled(order)
                || Refund.REFUND_FAILED.is(order.get("refund_status"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该订单当前不能申请售后");
        }
        long now = System.currentTimeMillis();
        ensureWithinWindow(order, now);
        if (hasInFlight(orderId)) throw new ResponseStatusException(HttpStatus.CONFLICT, "该订单已有处理中售后，请先查看处理进度");

        String type = text(body, "type");
        if (!List.of("full", "partial").contains(type)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择全额或部分退款");
        boolean accepted = Boolean.TRUE.equals(order.get("accepted"));
        boolean beforeAcceptance = !accepted && Fulfillment.AWAITING_MERCHANT.is(order.get("fulfill_status"));
        if (beforeAcceptance && !"full".equals(type)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "商户接单前仅支持全额退款");
        if (beforeAcceptance && !supportedChannel(order.get("paymentMode"))) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "微信退款渠道尚未接入，未创建退款申请");
        }

        long paid = number(order, "paid_cents");
        long refunded = number(order, "refunded_cents");
        long food = number(order, "food_cents");
        long foodRefunded = number(order, "food_refunded_cents");
        boolean full = "full".equals(type);
        long balance = paid - refunded;
        long requestedFood = full ? food - foodRefunded : parseCents(body.get("amountCents"));
        if (!full && (requestedFood <= 0 || requestedFood > food - foodRefunded)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "部分退款的餐品金额不能超过剩余可退餐品金额");
        }
        long delivery = deliveryRefund(order, full);
        long amount = full ? balance : requestedFood + delivery;
        if (amount <= 0 || amount > balance) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "退款金额超过该订单剩余可退金额");

        String refundId = "AS-" + UUID.randomUUID();
        String reason = text(body, "reason");
        String description = text(body, "description");
        if (reason.isBlank() || reason.length() > 120 || description.length() > 500) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写退款原因，补充说明不超过 500 字");
        InlinePhoto photo;
        try {
            photo = InlinePhoto.parse(text(body, "photo"), "售后凭证图片");
        } catch (IllegalArgumentException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, error.getMessage());
        }
        Refund status = beforeAcceptance ? Refund.REFUND_PROCESSING : Refund.AWAITING_MERCHANT_DECISION;
        RefundChannel channelStatus = beforeAcceptance ? RefundChannel.REFUND_SUBMISSION_PENDING : RefundChannel.REFUND_NOT_STARTED;
        insertRefundRecord(refundId, orderId, order.get("payment_id").toString(), reason, type, amount, delivery,
                status.name(), channelStatus.name(), now, RefundOperator.USER_REQUEST.name());
        var detail = new UserRefundDetail();
        detail.setRefundId(refundId);
        detail.setDescription(description);
        refundDetailMapper.insert(detail);
        if (photo != null) {
            var refundPhoto = new UserRefundPhoto();
            refundPhoto.setRefundId(refundId);
            refundPhoto.setPhotoData(photo.data());
            refundPhoto.setMediaType(photo.mediaType());
            refundPhotoMapper.insert(refundPhoto);
        }
        addEvent(refundId, RefundEvent.AFTER_SALE_REQUESTED, beforeAcceptance ? "商户尚未接单，按规则自动处理全额退款" : "售后申请已提交，等待商户处理", now);
        businessOrderMapper.updateRefundState(orderId, status.name(), true);
        if (beforeAcceptance) queueRefund(refundId, orderId, now);
        return detail(userId, refundId);
    }

    @Override
    @Transactional
    public Map<String, Object> merchantDecision(String refundId, String decision, String reason) {
        Map<String, Object> refund = lockedRefund(refundId);
        if (!Refund.AWAITING_MERCHANT_DECISION.is(refund.get("status"))) throw new ResponseStatusException(HttpStatus.CONFLICT, "该售后已处理或不在待处理状态");
        String orderId = refund.get("order_id").toString();
        if ("reject".equals(decision)) {
            if (reason == null || reason.isBlank() || reason.length() > 500) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写拒绝原因");
            refundRecordMapper.updateStatusChannelReasonAndOperator(refundId, "REFUND_REJECTED",
                    "MERCHANT_DECLINED", reason, "MERCHANT_ACTION");
            businessOrderMapper.updateRefundState(orderId, "REFUND_REJECTED", false);
            addEvent(refundId, RefundEvent.MERCHANT_REFUND_DECLINED, reason, System.currentTimeMillis());
        } else if ("approve".equals(decision)) {
            long now = System.currentTimeMillis();
            if ("partial".equals(refund.get("type"))) {
                var order = refundMapper.lockOrderForPartialApprove(orderId);
                long food = number(refund, "amount_cents") - number(refund, "delivery_refund_cents");
                long delivery = deliveryRefund(order, false);
                refundRecordMapper.updateAmounts(refundId, food + delivery, delivery);
            }
            refundRecordMapper.updateStatusChannelAndOperator(refundId, "REFUND_PROCESSING",
                    "REFUND_SUBMISSION_PENDING", "MERCHANT_ACTION");
            businessOrderMapper.updateRefundState(orderId, "REFUND_PROCESSING", null);
            addEvent(refundId, RefundEvent.MERCHANT_REFUND_APPROVED, "开始处理退款", now);
            queueRefund(refundId, orderId, now);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "处理决定无效");
        }
        return publicDetail(refundId);
    }

    @Override
    @Transactional
    public Map<String, Object> intervene(long userId, String refundId) {
        Map<String, Object> refund = ownedRefund(userId, refundId, true);
        String status = refund.get("status").toString();
        if (!List.of("REFUND_REJECTED", "AWAITING_MERCHANT_DECISION", "REFUND_VERIFYING").contains(status)) throw new ResponseStatusException(HttpStatus.CONFLICT, "当前售后状态不支持申请平台介入");
        boolean inChannel = Refund.REFUND_VERIFYING.is(status) && refundDetailMapper.existsWechatInChannel(refundId);
        if (inChannel && RefundOperator.USER_ESCALATED.is(refund.get("operator_code"))) return detail(userId, refundId);
        // 微信退款仍在核实时，平台介入只增加协调标记，避免停止渠道查单。
        String updatedStatus = inChannel ? status : "PLATFORM_REVIEW";
        refundRecordMapper.updateStatusAndOperator(refundId, updatedStatus, "USER_ESCALATED");
        businessOrderMapper.updateRefundWithIntervention(refund.get("order_id").toString(), updatedStatus, null, "USER_ESCALATED");
        addEvent(refundId, RefundEvent.USER_ESCALATED, "平台将协助核实处理", System.currentTimeMillis());
        return detail(userId, refundId);
    }

    @Override
    @Transactional
    public Map<String, Object> endAfterSale(long userId, String refundId) {
        Map<String, Object> refund = ownedRefund(userId, refundId, true);
        if (!Refund.REFUND_REJECTED.is(refund.get("status"))) throw new ResponseStatusException(HttpStatus.CONFLICT, "当前售后状态不能结束");
        refundRecordMapper.updateStatusAndOperator(refundId, "AFTER_SALE_ENDED", "USER_ENDED");
        businessOrderMapper.updateRefundState(refund.get("order_id").toString(), "AFTER_SALE_ENDED", false);
        addEvent(refundId, RefundEvent.AFTER_SALE_ENDED, "订单继续按当前履约状态处理", System.currentTimeMillis());
        return detail(userId, refundId);
    }

    @Override
    @Transactional
    public Map<String, Object> internalResult(String refundId, String outcome, String reason) {
        Map<String, Object> refund = lockedRefund(refundId);
        String current = refund.get("status").toString();
        if (!List.of("REFUND_PROCESSING", "REFUND_VERIFYING").contains(current)) throw new ResponseStatusException(HttpStatus.CONFLICT, "退款不处于可更新状态");
        long now = System.currentTimeMillis();
        String orderId = refund.get("order_id").toString();
        if ("success".equals(outcome)) {
            completeRefund(refundId, orderId, now, RefundChannel.WECHAT_REFUND_SUCCEEDED, "微信渠道确认退款成功");
        } else if ("failure".equals(outcome)) {
            String why = reason == null || reason.isBlank() ? "渠道明确返回失败" : reason.substring(0, Math.min(500, reason.length()));
            refundRecordMapper.updateStatusChannelReasonAndOperator(refundId, "REFUND_FAILED",
                    "REFUND_FAILED", why, "REFUND_CHANNEL");
            businessOrderMapper.updateRefundWithIntervention(orderId, "REFUND_FAILED", false, "REFUND_FAILED_OFFLINE_REQUIRED");
            refundDetailMapper.setOriginalOnlineFailure(refundId, why);
            addEvent(refundId, RefundEvent.ONLINE_REFUND_FAILED, why, now);
        } else if ("unknown".equals(outcome)) {
            String why = reason == null || reason.isBlank() ? "REFUND_VERIFICATION_REQUIRED" : reason.substring(0, Math.min(500, reason.length()));
            refundRecordMapper.updateStatusChannelReasonAndOperator(refundId, "REFUND_VERIFYING",
                    "REFUND_RESULT_UNKNOWN", why, "REFUND_CHANNEL");
            businessOrderMapper.updateRefundState(orderId, "REFUND_VERIFYING", true);
            addEvent(refundId, RefundEvent.REFUND_VERIFICATION_REQUIRED, "先核实原退款单状态，不重复发起退款", now);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "退款渠道结果无效");
        }
        return publicDetail(refundId);
    }

    @Override
    @Transactional
    public Map<String, Object> confirmOffline(String refundId, Map<String, Object> body) {
        Map<String, Object> refund = lockedRefund(refundId);
        if (!Refund.REFUND_FAILED.is(refund.get("status"))) throw new ResponseStatusException(HttpStatus.CONFLICT, "仅明确失败的退款可以登记线下处理");
        long actualAmount = parseCents(body.get("actualAmountCents"));
        long expectedAmount = number(refund, "amount_cents");
        if (actualAmount != expectedAmount) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "线下退款金额须与该申请金额一致");
        String channel = text(body, "channel"), proof = text(body, "proof");
        if (channel.isBlank() || channel.length() > 80 || proof.isBlank() || proof.length() > 500) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写线下渠道和处理凭据");
        String operator = text(body, "operator");
        if (operator.length() > 80) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "操作人无效");

        long now = System.currentTimeMillis();
        long actualAt = now;
        if (body.get("actualAt") != null) {
            try {
                actualAt = Long.parseLong(body.get("actualAt").toString());
            } catch (NumberFormatException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "线下实际退款时间无效");
            }
        }
        if (actualAt < number(refund, "created_at") || actualAt > now) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "线下实际退款时间无效");
        }
        // 原线上失败留在售后详情，线下凭据与处理时间单独保存。
        Object oldFailure = refund.get("channel_reason");
        refundMapper.upsertOriginalOnlineFailure(refundId, oldFailure);
        String orderId = refund.get("order_id").toString();
        completeRefund(refundId, orderId, actualAt, RefundChannel.OFFLINE_VERIFIED, "已核实线下实际退款成功：" + channel);
        refundMapper.markOfflineResolved(oldFailure, operator, channel, proof, operator.isEmpty() ? null : operator, actualAt, refundId);
        businessOrderMapper.updateRefundState(orderId, "OFFLINE_RESOLVED", null);
        addEvent(refundId, RefundEvent.OFFLINE_RESOLVED, "已记录实际退款渠道、凭据与时间", now);
        return publicDetail(refundId);
    }

    @Override
    public Map<String, Object> detail(long userId, String refundId) {
        ownedRefund(userId, refundId, false);
        Map<String, Object> result = publicDetail(refundId);
        result.put("lines", orderItemMapper.detailLines(String.valueOf(result.get("orderId"))));
        return result;
    }

    @Override
    @Scheduled(fixedDelayString = "${app.after-sale-scan-ms:15000}", initialDelayString = "${app.after-sale-initial-delay-ms:5000}")
    @Transactional
    public void scheduledWork() {
        processWaitingRefunds();
        escalateUnansweredRefunds();
        autoRefundUnacceptedOrders();
    }

    @Override
    @Transactional
    public void processWaitingRefunds() {
        long now = System.currentTimeMillis();
        List<String> ids = refundMapper.findWaitingRefundIds(paymentMode, now);
        for (String id : ids) {
            Map<String, Object> refund = lockedRefund(id);
            if (Refund.REFUND_QUEUED.is(refund.get("status"))) queueRefund(id, refund.get("order_id").toString(), now);
        }
    }

    @Override
    @Transactional
    public void escalateUnansweredRefunds() {
        long deadline = System.currentTimeMillis() - 3L * 60 * 60 * 1000;
        List<String> ids = refundRecordMapper.findUnansweredIdsBefore(deadline);
        for (String id : ids) {
            Map<String, Object> refund = lockedRefund(id);
            if (!Refund.AWAITING_MERCHANT_DECISION.is(refund.get("status"))) continue;
            refundRecordMapper.updateStatusAndOperator(id, "PLATFORM_REVIEW", "SYSTEM_ESCALATED");
            businessOrderMapper.updateRefundWithIntervention(refund.get("order_id").toString(),
                    "PLATFORM_REVIEW", null, "MERCHANT_REFUND_TIMEOUT");
            addEvent(id, RefundEvent.MERCHANT_TIMEOUT_ESCALATED, "商户超过 3 小时未处理售后", System.currentTimeMillis());
        }
    }

    @Override
    @Transactional
    public void autoRefundUnacceptedOrders() {
        List<String> orderIds = refundMapper.findUnacceptedOrderIds(System.currentTimeMillis());
        for (String orderId : orderIds) createTimeoutRefund(orderId);
    }

    @Override
    @Transactional
    public Map<String, Object> merchantDecisionInternal(String refundId, Map<String, Object> body) {
        return merchantDecision(refundId, text(body, "decision"), text(body, "reason"));
    }

    @Override
    @Transactional
    public Map<String, Object> merchantOperation(String merchant, String orderId, Map<String, Object> body) {
        String action = text(body, "action");
        String refundId = text(body, "refundId");
        String reason = text(body, "reason");
        if (reason.length() > 500) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "原因最多 500 个字符");
        if (!refundId.isBlank()) {
            // 先锁现有售后记录，沿用既有审核和渠道结果处理的加锁顺序。
            var matches = refundMapper.lockMerchantRefundStatus(refundId, orderId, merchant);
            if (matches.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "售后记录不存在");
            if ("reject".equals(action)) return merchantDecision(refundId, action, reason);
            if ("end".equals(action) && Refund.REFUND_REJECTED.is(matches.getFirst())) {
                refundRecordMapper.updateStatusAndOperator(refundId, "AFTER_SALE_ENDED", "MERCHANT_ENDED");
                businessOrderMapper.markMerchantEndedRefund(orderId);
                addEvent(refundId, RefundEvent.AFTER_SALE_ENDED, "双方协商不退款，履约节点保持不变", System.currentTimeMillis());
                return publicDetail(refundId);
            }
            if (!"approve".equals(action) || !Refund.AWAITING_MERCHANT_DECISION.is(matches.getFirst())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "该售后当前不能执行此操作");
            }
        } else if (!"negotiate".equals(action) || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请填写协商退款原因");
        }
        var orders = refundMapper.lockMerchantOrderForRefund(orderId, merchant);
        if (orders.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在");
        Map<String, Object> order = orders.getFirst();
        if (!supportedChannel(order.get("paymentMode"))) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "原支付单的真实退款渠道尚未接入");
        }
        if (!Boolean.TRUE.equals(order.get("accepted")) || Boolean.TRUE.equals(order.get("locking"))
                || order.get("rider_settled_at") != null
                || isSettled(order)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "该订单当前不能提交商户退款");
        }
        long now = System.currentTimeMillis();
        boolean negotiated = refundId.isBlank();
        String type = text(body, "type");
        if (negotiated) {
            String requestKey = text(body, "requestKey");
            if (!requestKey.matches("[A-Za-z0-9_-]{8,64}")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "协商退款请求编号无效");
            }
            // 超时或响应丢失后用原请求编号获取结果，防止重复扣减同一笔拆单。
            String scope = merchant + ":" + orderId + ":" + requestKey;
            refundId = "AS-M-" + UUID.nameUUIDFromBytes(scope.getBytes(StandardCharsets.UTF_8));
            var previous = refundMapper.lockNegotiatedRefund(refundId);
            if (!previous.isEmpty()) {
                var existing = previous.getFirst();
                if (!type.equals(existing.get("type")) || !reason.equals(existing.get("reason"))
                        || ("partial".equals(type) && number(existing, "amount_cents") - number(existing, "delivery_refund_cents")
                            != parseCents(body.get("amountCents")))
                        || Boolean.TRUE.equals(existing.get("restore_stock")) != Boolean.TRUE.equals(body.get("restoreStock"))) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "请求编号已用于其他退款内容，请刷新订单");
                }
                return publicDetail(refundId);
            }
            ensureWithinWindow(order, now);
            if (hasInFlight(orderId) || Refund.REFUND_FAILED.is(order.get("refund_status"))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "已有待处理退款，请查看原售后记录");
            }
        }
        long remaining = number(order, "paid_cents") - number(order, "refunded_cents");
        long food = number(order, "food_cents") - number(order, "food_refunded_cents");
        boolean full = "full".equals(type);
        long requestedFood = full ? food : parseCents(body.get("amountCents"));
        long delivery = deliveryRefund(order, full);
        long amount = full ? remaining : requestedFood + delivery;
        if (!List.of("full", "partial").contains(type) || amount <= 0 || amount > remaining
                || (!full && (requestedFood <= 0 || requestedFood > food))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "退款金额超过该订单剩余可退范围");
        }
        if (negotiated) {
            insertRefundRecord(refundId, orderId, order.get("payment_id").toString(), reason, type, amount, delivery,
                    "REFUND_PROCESSING", "REFUND_SUBMISSION_PENDING", now, "MERCHANT_NEGOTIATED");
            var detail = new UserRefundDetail();
            detail.setRefundId(refundId);
            detail.setDescription(reason);
            detail.setRestoreStock(Boolean.TRUE.equals(body.get("restoreStock")));
            refundDetailMapper.insert(detail);
        } else {
            refundRecordMapper.updateMerchantApproved(refundId, type, amount, delivery);
            refundMapper.upsertRestoreStock(refundId, Boolean.TRUE.equals(body.get("restoreStock")));
        }
        businessOrderMapper.updateRefundState(orderId, "REFUND_PROCESSING", true);
        addEvent(refundId, RefundEvent.MERCHANT_REFUND_CONFIRMED, negotiated ? reason : "商户同意退款申请", now);
        queueRefund(refundId, orderId, now);
        return publicDetail(refundId);
    }

    private void insertRefundRecord(String id, String orderId, String paymentId, String reason, String type,
                                    long amountCents, long deliveryRefundCents, String status, String channelStatus,
                                    long createdAt, String operatorCode) {
        var record = new RefundRecord();
        record.setId(id);
        record.setOrderId(orderId);
        record.setPaymentId(paymentId);
        record.setReason(reason);
        record.setType(type);
        record.setAmountCents(amountCents);
        record.setDeliveryRefundCents(deliveryRefundCents);
        record.setStatus(status);
        record.setChannelStatus(channelStatus);
        record.setCreatedAt(createdAt);
        record.setOperatorCode(operatorCode);
        refundRecordMapper.insert(record);
    }

    private static boolean isSettled(Map<String, Object> order) {
        return order.get("merchant_settled_at") != null
            || List.of("WITHDRAWABLE", "SETTLED", "WITHDRAWN").contains(order.get("settlement_status"));
    }

    private long deliveryRefund(Map<String, Object> order, boolean full) {
        if (!full && order.get("pickup_rider_id") != null) return 0;
        return number(order, "delivery_cents") - (number(order, "refunded_cents") - number(order, "food_refunded_cents"));
    }

    private void createTimeoutRefund(String orderId) {
        List<Map<String, Object>> rows = refundMapper.lockOrderForTimeoutRefund(orderId);
        if (rows.isEmpty()) return;
        Map<String, Object> order = rows.get(0);
        long amount = number(order, "paid_cents") - number(order, "refunded_cents");
        if (amount <= 0) return;
        String refundId = "AS-AUTO-" + UUID.randomUUID();
        long now = System.currentTimeMillis();
        insertRefundRecord(refundId, orderId, order.get("payment_id").toString(), "商户接单超时", "full", amount,
                deliveryRefund(order, true), "REFUND_PROCESSING", "REFUND_SUBMISSION_PENDING", now,
                RefundOperator.SYSTEM_TIMEOUT.name());
        var detail = new UserRefundDetail();
        detail.setRefundId(refundId);
        detail.setDescription("商户超过运营配置的接单时限未接单");
        refundDetailMapper.insert(detail);
        businessOrderMapper.updateRefundState(orderId, "REFUND_PROCESSING", true);
        addEvent(refundId, RefundEvent.ORDER_TIMEOUT_REFUND_REQUESTED, "接单超时时长按运营配置执行", now);
        if (supportedChannel(order.get("paymentMode"))) queueRefund(refundId, orderId, now);
        else {
            refundRecordMapper.updateStatusChannelReason(refundId, "REFUND_FAILED",
                    "REFUND_CHANNEL_UNCONFIGURED", "微信退款渠道未配置，需管理员线下核实");
            businessOrderMapper.updateRefundWithIntervention(orderId, "REFUND_FAILED", false, "REFUND_CHANNEL_UNCONFIGURED");
            addEvent(refundId, RefundEvent.REFUND_CHANNEL_UNCONFIGURED, "已标记人工处理；未对微信渠道发出退款请求", System.currentTimeMillis());
        }
    }

    private void queueRefund(String refundId, String orderId, long now) {
        Map<String, Object> order = businessOrderMapper.lockPaymentIdById(orderId).get(0);
        String paymentId = order.get("payment_id").toString();
        Map<String, Object> payment = paymentOrderMapper.lockRefundFieldsById(paymentId).get(0);
        // 全部模拟提交入口都检查支付单原始渠道，切换环境模式不会模拟退真实款项。
        if (!supportedChannel(payment.get("payment_mode"))) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "原支付单的真实退款渠道尚未接入");
        }
        int count = ((Number) payment.get("refund_count")).intValue();
        Object lastRaw = payment.get("last_refund_at");
        Long last = lastRaw instanceof Number n ? n.longValue() : null;
        if (count >= 50) {
            refundRecordMapper.updateStatusAndChannel(refundId, "PLATFORM_REVIEW", "REFUND_LIMIT_REACHED");
            businessOrderMapper.updateRefundWithIntervention(orderId, "PLATFORM_REVIEW", false, "REFUND_LIMIT_REACHED");
            addEvent(refundId, RefundEvent.PLATFORM_REVIEW, "该合并支付单已达到退款次数限制", now);
            return;
        }
        if (last != null && now - last < REFUND_INTERVAL_MILLIS) {
            long waitUntil = last + REFUND_INTERVAL_MILLIS;
            refundRecordMapper.updateStatusAndChannel(refundId, "REFUND_QUEUED", "REFUND_INTERVAL_LIMIT");
            refundDetailMapper.setWaitUntil(refundId, waitUntil);
            businessOrderMapper.updateRefundState(orderId, "REFUND_PROCESSING", true);
            addEvent(refundId, RefundEvent.REFUND_QUEUED, "同一合并支付单退款需间隔处理", now);
            return;
        }
        paymentOrderMapper.incrementRefundCount(paymentId, now);
        if ("wechat".equals(payment.get("payment_mode"))) {
            // 先提交本地售后与固定退款单号，异步任务再调用微信。
            refundDetailMapper.setWechatNextAt(refundId, now);
            refundRecordMapper.updateStatusAndChannel(refundId, "REFUND_PROCESSING", "WECHAT_REFUND_SUBMISSION_PENDING");
            return;
        }
        refundRecordMapper.updateStatusAndChannel(refundId, "REFUND_PROCESSING", "MOCK_REFUND_PROCESSING");
        completeRefund(refundId, orderId, now, RefundChannel.MOCK_REFUND_SUCCEEDED, "本地模拟退款成功；未调用微信支付");
    }

    @Override
    @Scheduled(fixedDelayString = "${app.wechat-refund-scan-ms:10000}")
    public void processWechatRefunds() {
        var ids = refundMapper.findDueWechatRefundIds(System.currentTimeMillis());
        var transactions = new TransactionTemplate(transactionManager);
        for (String id : ids) {
            try {
                transactions.executeWithoutResult(status -> processWechatRefund(id));
            } catch (RuntimeException error) {
                LoggerFactory.getLogger(RefundServiceImpl.class).warn("微信退款待核实：{}", id);
            }
        }
    }

    private void processWechatRefund(String id) {
        var refund = lockedRefund(id);
        if (!List.of("REFUND_PROCESSING", "REFUND_VERIFYING").contains(refund.get("status"))) return;
        var detail = refundDetailMapper.lockWechatState(id).get(0);
        long now = System.currentTimeMillis();
        if (detail.get("wechat_next_at") == null || number(detail, "wechat_next_at") > now) return;
        var payment = paymentOrderMapper.lockById(refund.get("payment_id").toString()).get(0);
        if (!"wechat".equals(payment.get("payment_mode")) || !Payment.PAYMENT_SUCCEEDED.is(payment.get("status"))) return;
        var config = wechatConfigurationService.payment(number(payment, "wechat_config_version"));
        boolean attempted = Boolean.TRUE.equals(detail.get("wechat_attempted"));
        refundDetailMapper.updateWechatAttempt(id, now + REFUND_INTERVAL_MILLIS, true);
        JsonNode response;
        try {
            response = attempted ? wechatPayService.queryRefund(config, id) : null;
            if (response == null || "RESOURCE_NOT_EXISTS".equals(response.path("code").asText())) {
                // 实际请求也按原支付单间隔提交，包括网络超时后的原单重试。
                long lastSubmit = number(payment, "wechat_refund_last_submit_at");
                if (now - lastSubmit < REFUND_INTERVAL_MILLIS) {
                    refundDetailMapper.updateWechatAttempt(id, lastSubmit + REFUND_INTERVAL_MILLIS, attempted);
                    return;
                }
                paymentOrderMapper.setWechatRefundLastSubmitAt(payment.get("id").toString(), now);
                response = wechatPayService.refund(config, payment.get("transaction_id").toString(), id,
                    number(refund, "amount_cents"), number(payment, "amount_cents"));
            }
        } catch (ResponseStatusException error) {
            refundRecordMapper.updateStatusAndChannel(id, "REFUND_VERIFYING", "WECHAT_REFUND_CONFIRMATION_PENDING");
            return;
        }
        var amount = response.path("amount");
        if (!id.equals(response.path("out_refund_no").asText())
                || !payment.get("transaction_id").equals(response.path("transaction_id").asText())
                || amount.path("refund").asLong(-1) != number(refund, "amount_cents")
                || amount.path("total").asLong(-1) != number(payment, "amount_cents")
                || !"CNY".equals(amount.path("currency").asText())) {
            refundRecordMapper.updateStatusAndChannel(id, "REFUND_VERIFYING", "WECHAT_REFUND_CONFIRMATION_PENDING");
            return;
        }
        switch (response.path("status").asText()) {
            case "SUCCESS" -> internalResult(id, "success", "");
            case "CLOSED", "ABNORMAL" -> internalResult(id, "failure", "微信退款已关闭或异常，需人工核实");
            default -> refundRecordMapper.updateChannelStatus(id, "WECHAT_REFUND_PROCESSING");
        }
    }

    private void completeRefund(String refundId, String orderId, long now, RefundChannel channelStatus, String message) {
        Map<String, Object> order = businessOrderMapper.lockForCompleteRefund(orderId).get(0);
        Map<String, Object> refund = refundRecordMapper.lockForComplete(refundId).get(0);
        long amount = number(refund, "amount_cents");
        long remainingPaid = number(order, "paid_cents") - number(order, "refunded_cents");
        long remainingFood = number(order, "food_cents") - number(order, "food_refunded_cents");
        // 部分退款只退餐品及符合条件的配送费。剩余全退时才退回整笔餐盒费。
        boolean full = "full".equals(refund.get("type"));
        long boxRefund = full ? number(order, "box_fee_cents") : 0;
        long delivery = full ? deliveryRefund(order, true) : number(refund, "delivery_refund_cents");
        long foodRefund = amount - delivery - boxRefund;
        if (amount <= 0 || amount > remainingPaid || foodRefund < 0 || foodRefund > remainingFood
                || (full && (amount != remainingPaid || foodRefund != remainingFood))
                || delivery > deliveryRefund(order, true)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "退款金额状态已变化，不能完成本次退款");
        }
        refundMapper.applyCompletedRefundToOrder(amount, foodRefund, now, orderId);
        refundMapper.setFirstClosedAtIfNull(now, orderId);
        refundRecordMapper.markSucceeded(refundId, delivery, channelStatus.name());
        boolean restore = !Boolean.TRUE.equals(order.get("accepted")) && Fulfillment.AWAITING_MERCHANT.is(order.get("fulfill_status"));
        if (Boolean.TRUE.equals(order.get("accepted"))) {
            // 同一订单多次部分退款，只能恢复一份原订单库存。
            restore = refundMapper.markStockRestoredIfRequested(refundId, orderId) == 1;
        }
        if (restore) restoreStock(orderId);
        deliveryLocationMapper.deleteByOrderId(orderId);
        addEvent(refundId, RefundEvent.REFUND_SUCCEEDED_ORDER_CLOSED, message, now);
    }

    private void restoreStock(String orderId) {
        for (UserOrderItem item : orderItemMapper.listProductQuantities(orderId)) {
            refundMapper.restoreProductStock(item.getQuantity(), item.getProductId());
        }
    }

    private boolean hasInFlight(String orderId) {
        return refundRecordMapper.countInFlightByOrderId(orderId) > 0;
    }

    private void ensureWithinWindow(Map<String, Object> order, long now) {
        Long completedAt = nullableNumber(order.get("completed_at"));
        Long firstClosedAt = nullableNumber(order.get("first_closed_at"));
        Long deadline = null;
        if (completedAt != null) deadline = completedAt + DAY_MILLIS;
        else if (firstClosedAt != null) deadline = firstClosedAt + DAY_MILLIS;
        if (deadline != null && now > deadline) throw new ResponseStatusException(HttpStatus.GONE, "已超过售后申请时限");
    }

    private Map<String, Object> lockedOrder(long userId, String orderId) {
        List<Map<String, Object>> rows = refundMapper.lockOrderForUserApply(orderId, userId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "订单不存在");
        return rows.get(0);
    }

    private Map<String, Object> ownedRefund(long userId, String refundId, boolean lock) {
        List<Map<String, Object>> rows = refundMapper.findOwnedRefund(refundId, userId, lock);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "售后记录不存在");
        return rows.get(0);
    }

    private Map<String, Object> lockedRefund(String refundId) {
        List<Map<String, Object>> rows = refundRecordMapper.lockById(refundId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "售后记录不存在");
        return rows.get(0);
    }

    @Override
    public RefundPhotoVo userPhoto(long userId, String refundId) {
        ownedRefund(userId, refundId, false);
        UserRefundPhoto photo = refundPhotoMapper.findByRefundId(refundId);
        if (photo == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "售后凭证图片不存在");
        return new RefundPhotoVo(photo.getPhotoData(), photo.getMediaType());
    }

    private Map<String, Object> publicDetail(String refundId) {
        List<Map<String, Object>> rows = refundMapper.findPublicDetail(refundId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "售后记录不存在");
        Map<String, Object> result = new LinkedHashMap<>(rows.get(0));
        result.put("events", refundMapper.listEventsByRefundId(refundId));
        return result;
    }

    private void addEvent(String refundId, RefundEvent status, String message, long now) {
        var event = new UserAfterSaleEvent();
        event.setRefundId(refundId);
        event.setStatus(status.name());
        event.setMessage(message);
        event.setCreatedAt(Timestamp.from(Instant.ofEpochMilli(now)));
        afterSaleEventMapper.insert(event);
    }

    private boolean supportedChannel(Object originalMode) {
        return "wechat".equals(originalMode) || mockChannel(originalMode);
    }

    private boolean mockChannel(Object originalMode) {
        return "mock".equalsIgnoreCase(paymentMode) && "mock".equalsIgnoreCase(String.valueOf(originalMode));
    }

    private static long parseCents(Object value) {
        try { return Long.parseLong(String.valueOf(value)); }
        catch (Exception exception) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "退款金额格式无效"); }
    }

    private static long number(Map<String, Object> map, String key) { Object value = map.get(key); return value == null ? 0L : ((Number) value).longValue(); }
    private static Long nullableNumber(Object value) { return value == null ? null : ((Number) value).longValue(); }
    private static String text(Map<String, Object> body, String key) { return body.get(key) == null ? "" : body.get(key).toString().trim(); }
}
