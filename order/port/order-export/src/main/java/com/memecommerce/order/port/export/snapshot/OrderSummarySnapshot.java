package com.memecommerce.order.port.export.snapshot;

import com.memecommerce.order.domain.entity.OrderSummary;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderSummarySnapshot {
  private final int totalCount;
  private final int prepareCount;
  private final int paymentPendingCount;
  private final int paidCount;
  private final int shippingCount;
  private final int completedCount;
  private final int rejectedCount;
  private final int refundingCount;
  private final int cancelledCount;
  private final int refundedCount;
  private final int deletedCount;
  private final String updatedAt;

  @Builder
  private OrderSummarySnapshot(
      int totalCount,
      int prepareCount,
      int paymentPendingCount,
      int paidCount,
      int shippingCount,
      int completedCount,
      int rejectedCount,
      int refundingCount,
      int cancelledCount,
      int refundedCount,
      int deletedCount,
      Instant updatedAt) {
    this.totalCount = totalCount;
    this.prepareCount = prepareCount;
    this.paymentPendingCount = paymentPendingCount;
    this.paidCount = paidCount;
    this.shippingCount = shippingCount;
    this.completedCount = completedCount;
    this.rejectedCount = rejectedCount;
    this.refundingCount = refundingCount;
    this.cancelledCount = cancelledCount;
    this.refundedCount = refundedCount;
    this.deletedCount = deletedCount;
    this.updatedAt = isoInstant(updatedAt);
  }

  public static OrderSummarySnapshot empty() {
    return OrderSummarySnapshot.builder().build();
  }

  public static OrderSummarySnapshot from(OrderSummary summary) {
    if (summary == null) {
      return empty();
    }
    return OrderSummarySnapshot.builder()
        .totalCount(Math.max(summary.getTotalCount(), 0))
        .prepareCount(Math.max(summary.getPrepareCount(), 0))
        .paymentPendingCount(Math.max(summary.getPaymentPendingCount(), 0))
        .paidCount(Math.max(summary.getPaidCount(), 0))
        .shippingCount(Math.max(summary.getShippingCount(), 0))
        .completedCount(Math.max(summary.getCompletedCount(), 0))
        .rejectedCount(Math.max(summary.getRejectedCount(), 0))
        .refundingCount(Math.max(summary.getRefundingCount(), 0))
        .cancelledCount(Math.max(summary.getCancelledCount(), 0))
        .refundedCount(Math.max(summary.getRefundedCount(), 0))
        .deletedCount(Math.max(summary.getDeletedCount(), 0))
        .updatedAt(summary.getUpdatedAt())
        .build();
  }

  private static String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
