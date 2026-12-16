package com.memecommerce.order.infra.refund.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.order.domain.entity.OrderStatus;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RefundOrderTxnDdbRequestMapperTest {

  @Test
  void refundStart_updatesHistoryAndMovesSummaryFromPaidToRefunding() {
    Instant now = Instant.parse("2026-09-02T00:00:00Z");

    var history = RefundOrderTxnDdbRequestMapper.buildRefundHistoryUpdate("orders", "order-1", now);
    var summary =
        RefundOrderTxnDdbRequestMapper.buildRefundSummaryUpdate(
            "orders", "user-1", OrderStatus.PAID, now);

    assertEquals("ORDER_HISTORY_SUMMARY#order-1", history.key().get("id").s());
    assertEquals("REFUNDING", history.expressionAttributeValues().get(":refunding").s());
    assertEquals("ORDER_SUMMARY#user-1", summary.key().get("id").s());
    assertEquals("paidCount", summary.expressionAttributeNames().get("#fromCount"));
    assertEquals("refundingCount", summary.expressionAttributeNames().get("#refundingCount"));
    assertEquals("-1", summary.expressionAttributeValues().get(":minusOne").n());
    assertEquals("1", summary.expressionAttributeValues().get(":one").n());
  }
}
