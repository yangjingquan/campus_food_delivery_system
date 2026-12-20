package com.campusfood.user.service;

import com.campusfood.user.mapper.*;
import com.campusfood.user.service.impl.RefundServiceImpl;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class BoxFeeRefundTest {
    private final RefundMapper refunds = mock(RefundMapper.class);
    private final RefundRecordMapper records = mock(RefundRecordMapper.class);
    private final BusinessOrderMapper orders = mock(BusinessOrderMapper.class);
    private final RefundServiceImpl service = new RefundServiceImpl(refunds, records,
            mock(UserRefundDetailMapper.class), mock(UserRefundPhotoMapper.class),
            mock(UserAfterSaleEventMapper.class), orders, mock(PaymentOrderMapper.class),
            mock(UserOrderItemMapper.class), mock(DeliveryLocationMapper.class));

    private void complete(String id, String type, long amount, long delivery, long refunded, long foodRefunded) {
        when(records.lockById(id)).thenReturn(List.of(Map.of("status", "REFUND_PROCESSING", "order_id", "O")));
        when(records.lockForComplete(id)).thenReturn(List.of(Map.of(
                "type", type, "amount_cents", amount, "delivery_refund_cents", delivery)));
        when(orders.lockForCompleteRefund("O")).thenReturn(List.of(Map.of(
                "paid_cents", 5000, "food_cents", 4400, "box_fee_cents", 200, "delivery_cents", 400,
                "refunded_cents", refunded, "food_refunded_cents", foodRefunded, "accepted", true)));
        when(refunds.findPublicDetail(id)).thenReturn(List.of(Map.of("id", id)));
        service.internalResult(id, "success", "");
        verify(records).markSucceeded(eq(id), eq(delivery), anyString());
    }

    @Test
    void fullRefundSeparatesFoodBoxesAndDelivery() {
        complete("full", "full", 5000, 400, 0, 0);
        verify(refunds).applyCompletedRefundToOrder(eq(5000L), eq(4400L), anyLong(), eq("O"));
    }

    @Test
    void remainingRefundIncludesBoxesOnceWhenDeliveryAlreadyReturned() {
        complete("first", "partial", 1400, 400, 0, 0);
        verify(refunds).applyCompletedRefundToOrder(eq(1400L), eq(1000L), anyLong(), eq("O"));
        complete("last", "full", 3600, 0, 1400, 1000);
        verify(refunds).applyCompletedRefundToOrder(eq(3600L), eq(3400L), anyLong(), eq("O"));
    }

    @Test
    void remainingBoxesCanBeRefundedAfterAllFoodAndDelivery() {
        complete("last", "full", 200, 0, 4800, 4400);
        verify(refunds).applyCompletedRefundToOrder(eq(200L), eq(0L), anyLong(), eq("O"));
    }
}
