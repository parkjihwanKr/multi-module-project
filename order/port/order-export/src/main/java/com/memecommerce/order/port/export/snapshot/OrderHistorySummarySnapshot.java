package com.memecommerce.order.port.export.snapshot;

import com.memecommerce.order.domain.entity.OrderHistorySummary;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class OrderHistorySummarySnapshot {
  private final String id;
  private final String orderedSub;
  private final String orderType;
  private final String targetId;
  private final String itemName;
  private final String itemCoverImageKey;
  private final String status;
  private final String totalPrice;
  private final Long quantity;
  private final String createdAt;
  private final String paidAt;
  private final String updatedAt;

  @Builder
  private OrderHistorySummarySnapshot(
      String id,
      String orderedSub,
      String orderType,
      String targetId,
      String itemName,
      String itemCoverImageKey,
      String status,
      String totalPrice,
      Long quantity,
      String createdAt,
      String paidAt,
      String updatedAt) {
    this.id = id;
    this.orderedSub = orderedSub;
    this.orderType = orderType;
    this.targetId = targetId;
    this.itemName = itemName;
    this.itemCoverImageKey = itemCoverImageKey;
    this.status = status;
    this.totalPrice = totalPrice;
    this.quantity = quantity;
    this.createdAt = createdAt;
    this.paidAt = paidAt;
    this.updatedAt = updatedAt;
  }

  public static OrderHistorySummarySnapshot from(OrderHistorySummary historySummary) {
    return OrderHistorySummarySnapshot.builder()
        .id(historySummary.getId())
        .orderedSub(historySummary.getOrderedSub())
        .orderType(historySummary.getOrderType().getCode())
        .targetId(historySummary.getTargetId())
        .itemName(historySummary.getItemName())
        .itemCoverImageKey(historySummary.getItemCoverImageKey())
        .status(historySummary.getStatus().getCode())
        .totalPrice(decimal(historySummary.getTotalPrice()))
        .quantity(historySummary.getQuantity())
        .createdAt(isoInstant(historySummary.getCreatedAt()))
        .paidAt(isoInstant(historySummary.getPaidAt()))
        .updatedAt(isoInstant(historySummary.getUpdatedAt()))
        .build();
  }

  private static String isoInstant(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }

  private static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }
}
