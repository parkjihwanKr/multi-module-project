package com.memecommerce.order.port.usecase.response;

import com.memecommerce.order.domain.entity.Order;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetOrderResponse {
  private final String id;
  private final String orderType;
  private final String productId;
  private final Long quantity;
  private final String orderStatus;
  private final String idempotencyKey;
  private final BigDecimal totalPrice;
  private final Instant createdAt;
  private final Instant paidAt;
  private final Instant cancelledAt;
  private final String cancelReason;
  private final String itemName;
  private final String itemDescription;
  private final String itemCoverImageKey;
  private final String itemOwnerNickname;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

  public static GetOrderResponse from(Order order) {
    return GetOrderResponse.builder()
        .id(order.getId())
        .orderType(order.getOrderType().getCode())
        .productId(order.getTargetId())
        .quantity(order.getQuantity())
        .orderStatus(order.getStatus() == null ? null : order.getStatus().getCode())
        .idempotencyKey(order.getIdempotencyKey())
        .totalPrice(order.getTotalPrice())
        .createdAt(order.getCreatedAt())
        .paidAt(order.getPaidAt())
        .cancelledAt(order.getCancelledAt())
        .cancelReason(order.getCancelReason() == null ? null : order.getCancelReason().getCode())
        .itemName(order.getItemName())
        .itemDescription(order.getItemDescription())
        .itemCoverImageKey(order.getItemCoverImageKey())
        .itemOwnerNickname(order.getItemOwnerNickname())
        .recipientName(order.getRecipientName())
        .recipientPhoneNumber(order.getRecipientPhoneNumber())
        .recipientAddress(order.getRecipientAddress())
        .shippingMemo(order.getShippingMemo())
        .build();
  }
}
