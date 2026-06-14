package com.memecommerce.order.port.usecase.response;

import com.memecommerce.order.domain.entity.Order;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetMyItemOrderResponse {
  private final String id;
  private final String orderType;
  private final String productId;
  private final Long quantity;
  private final String itemOwnerNickname;
  private final String orderStatus;
  private final BigDecimal totalPrice;
  private final String createdAt;
  private final String paidAt;
  private final String cancelledAt;
  private final String cancelReason;
  private final String paymentProvider;
  private final String paymentMethod;
  private final String itemCoverImageKey;

  public static GetMyItemOrderResponse toGetMyProductOrderResult(Order order) {
    return GetMyItemOrderResponse.builder()
        .id(order.getId())
        .orderType(order.getOrderType().getCode())
        .productId(order.getTargetId())
        .orderStatus(order.getStatus().getCode())
        .quantity(order.getQuantity())
        .createdAt(order.getCreatedAt() != null ? order.getCreatedAt().toString() : null)
        .cancelReason(
            order.getCancelReason() != null && order.getCancelReason().getCode() != null
                ? order.getCancelReason().getCode()
                : null)
        .cancelledAt(order.getCancelledAt() != null ? order.getCancelledAt().toString() : null)
        .paidAt(order.getPaidAt() != null ? order.getPaidAt().toString() : null)
        .totalPrice(order.getTotalPrice())
        .paymentProvider(order.getPaymentProvider())
        .paymentMethod(order.getPaymentMethod())
        .itemOwnerNickname(order.getItemOwnerNickname())
        .itemCoverImageKey(order.getItemCoverImageKey())
        .build();
  }
}
