package com.memecommerce.order.port.usecase.snapshot;

import com.memecommerce.order.domain.entity.OrderHistorySummary;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.usecase.support.OrderPortUseCaseSupport;
import java.math.BigDecimal;
import java.time.Instant;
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
      String id, String orderedSub, OrderType orderType,
      String targetId, String itemName, String itemCoverImageKey,
      OrderStatus status, BigDecimal totalPrice, Long quantity,
      Instant createdAt, Instant paidAt, Instant updatedAt) {
    this.id = id;
    this.orderedSub = orderedSub;
    this.orderType = orderType.getCode();
    this.targetId = targetId;
    this.itemName = itemName;
    this.itemCoverImageKey = itemCoverImageKey;
    this.status = status.getCode();
    this.totalPrice = OrderPortUseCaseSupport.decimal(totalPrice);
    this.quantity = quantity;
    this.createdAt = OrderPortUseCaseSupport.isoInstant(createdAt);
    this.paidAt = OrderPortUseCaseSupport.isoInstant(paidAt);
    this.updatedAt = OrderPortUseCaseSupport.isoInstant(updatedAt);
  }

  public static OrderHistorySummarySnapshot from(OrderHistorySummary historySummary){
    return OrderHistorySummarySnapshot.builder()
        .id(historySummary.getId())
        .orderedSub(historySummary.getOrderedSub())
        .orderType(historySummary.getOrderType())
        .targetId(historySummary.getTargetId())
        .itemName(historySummary.getItemName())
        .itemCoverImageKey(historySummary.getItemCoverImageKey())
        .status(historySummary.getStatus())
        .totalPrice(historySummary.getTotalPrice())
        .quantity(historySummary.getQuantity())
        .createdAt(historySummary.getCreatedAt())
        .paidAt(historySummary.getPaidAt())
        .updatedAt(historySummary.getUpdatedAt())
        .build();
  }
}
