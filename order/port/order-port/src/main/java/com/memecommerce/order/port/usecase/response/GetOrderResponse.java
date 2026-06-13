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
  private final String productName;
  private final String productDescription;
  private final String productCoverImageKey;
  private final String productOwnerNickname;
  private final String recipientName;
  private final String recipientPhoneNumber;
  private final String recipientAddress;
  private final String shippingMemo;

  public static GetOrderResponse from(Order order) {
    return GetOrderResponse.builder()
        .id(order.getId())
        .orderType(order.getOrderType().getCode())
        .productId(order.getProductId())
        .quantity(order.getQuantity())
        .orderStatus(order.getStatus() == null ? null : order.getStatus().getCode())
        .idempotencyKey(order.getIdempotencyKey())
        .totalPrice(order.getTotalPrice())
        .createdAt(order.getCreatedAt())
        .paidAt(order.getPaidAt())
        .cancelledAt(order.getCancelledAt())
        .cancelReason(order.getCancelReason() == null ? null : order.getCancelReason().getCode())
        .productName(order.getProductName())
        .productDescription(order.getProductDescription())
        .productCoverImageKey(order.getProductCoverImageKey())
        .productOwnerNickname(order.getProductOwnerNickname())
        .recipientName(order.getRecipientName())
        .recipientPhoneNumber(order.getRecipientPhoneNumber())
        .recipientAddress(order.getRecipientAddress())
        .shippingMemo(order.getShippingMemo())
        .build();
  }
}
